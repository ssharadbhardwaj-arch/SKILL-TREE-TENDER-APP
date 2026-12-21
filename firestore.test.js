import { test, before, after, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} from '@firebase/rules-unit-testing';

const PROJECT_ID = 'gen-lang-client-0679632005';
let testEnv;

before(async () => {
  const rules = fs.readFileSync('firestore.rules', 'utf8');
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: '127.0.0.1',
      port: 8085,
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

function validWorkspacePayload(uid, extra = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    ownerId: uid,
    version: 1,
    darkMode: false,
    payload: {
      tenders: [],
      projects: [],
      transactions: [],
    },
    createdAt: past,
    updatedAt: past,
    ...extra,
  };
}

function validUserProfile(uid, role = 'Operations User', extra = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    uid,
    displayName: 'STCL Team Member',
    role,
    department: 'Operations',
    designation: 'Analyst',
    darkMode: false,
    biometricEnabled: false,
    createdAt: past,
    updatedAt: past,
    ...extra,
  };
}

test('unauthenticated users are denied read and write on workspaces and users', async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection('workspaces').doc('userA').get());
  await assertFails(db.collection('workspaces').doc('userA').set(validWorkspacePayload('userA')));
  await assertFails(db.collection('users').doc('userA').get());
  await assertFails(db.collection('users').doc('userA').set(validUserProfile('userA')));
});

test('owner can create, read, and partially update own workspace while preserving ownerId and createdAt', async () => {
  const db = testEnv.authenticatedContext('userA', { email: 'alice@example.com', email_verified: true }).firestore();
  const ref = db.collection('workspaces').doc('userA');
  const created = validWorkspacePayload('userA');
  await assertSucceeds(ref.set(created));
  await assertSucceeds(ref.get());
  await assertSucceeds(ref.update({
    version: 1,
    darkMode: true,
    payload: { tenders: [{ id: 'tnd-1' }], projects: [], transactions: [] },
    updatedAt: new Date(Date.now() - 1000),
  }));
});

test('cross-user read/write on workspaces is denied', async () => {
  const dbA = testEnv.authenticatedContext('userA', { email: 'alice@example.com', email_verified: true }).firestore();
  const dbB = testEnv.authenticatedContext('userB', { email: 'bob@example.com', email_verified: true }).firestore();
  await assertSucceeds(dbA.collection('workspaces').doc('userA').set(validWorkspacePayload('userA')));
  await assertFails(dbB.collection('workspaces').doc('userA').get());
  await assertFails(dbB.collection('workspaces').doc('userA').set(validWorkspacePayload('userA')));
});

test('workspace rejects unexpected keys, future timestamps, string payload, and immutable field changes', async () => {
  const db = testEnv.authenticatedContext('userA', { email: 'alice@example.com', email_verified: true }).firestore();
  const ref = db.collection('workspaces').doc('userA');

  // Unexpected key
  await assertFails(ref.set(validWorkspacePayload('userA', { evilKey: true })));
  // Future timestamp
  await assertFails(ref.set(validWorkspacePayload('userA', { updatedAt: new Date(Date.now() + 600_000) })));
  // String blob payload rejected (must be map)
  await assertFails(ref.set(validWorkspacePayload('userA', { payload: '{"tenders":[]}' })));

  await assertSucceeds(ref.set(validWorkspacePayload('userA')));
  // Immutable ownerId change
  await assertFails(ref.update({ ownerId: 'userB', updatedAt: new Date(Date.now() - 500) }));
  // Immutable createdAt change
  await assertFails(ref.update({ createdAt: new Date(Date.now() - 100_000), updatedAt: new Date(Date.now() - 500) }));
});

test('owner filtered workspace list query succeeds; unfiltered list fails for non-admin', async () => {
  const dbA = testEnv.authenticatedContext('userA', { email: 'alice@example.com', email_verified: true }).firestore();
  await assertSucceeds(dbA.collection('workspaces').doc('userA').set(validWorkspacePayload('userA')));
  await assertSucceeds(dbA.collection('workspaces').where('ownerId', '==', 'userA').get());
  await assertFails(dbA.collection('workspaces').get());
});

test('user profile self-creation forbids privilege escalation except bootstrapped verified admin', async () => {
  const regularDb = testEnv.authenticatedContext('userA', { email: 'alice@example.com', email_verified: true }).firestore();
  await assertFails(regularDb.collection('users').doc('userA').set(validUserProfile('userA', 'Super Administrator')));
  await assertSucceeds(regularDb.collection('users').doc('userA').set(validUserProfile('userA', 'Operations User')));

  // Cannot escalate role on update
  await assertFails(regularDb.collection('users').doc('userA').update({
    role: 'Super Administrator',
    updatedAt: new Date(Date.now() - 500),
  }));

  // Unverified email matching admin email cannot escalate
  const spoofDb = testEnv.authenticatedContext('spoof', { email: 'ssharadbhardwaj@gmail.com', email_verified: false }).firestore();
  await assertFails(spoofDb.collection('users').doc('spoof').set(validUserProfile('spoof', 'Super Administrator')));

  // Verified bootstrapped admin can create Super Administrator profile
  const adminDb = testEnv.authenticatedContext('adminUid', { email: 'ssharadbhardwaj@gmail.com', email_verified: true }).firestore();
  await assertSucceeds(adminDb.collection('users').doc('adminUid').set(validUserProfile('adminUid', 'Super Administrator')));
});
