package com.example.skilltreestcl.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.skilltreestcl.R
import com.example.skilltreestcl.model.AppState
import com.example.skilltreestcl.model.UserRoles
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

private val Context.stclDataStore by preferencesDataStore(name = "stcl_local_cache")

data class WorkspaceSnapshot(
    val state: AppState,
    val fromCache: Boolean,
    val hasPendingWrites: Boolean,
)

class WorkspaceRepository(
    context: Context,
    private val uid: String,
) {
    private val appContext = context.applicationContext
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    private val workspaceRef = db.collection("workspaces").document(uid)
    private val userProfileRef = db.collection("users").document(uid)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val cacheKey = stringPreferencesKey("workspace_json_$uid")

    fun observeWorkspace(): Flow<WorkspaceSnapshot?> {
        return workspaceRef.snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) {
                    null
                } else {
                    val payloadMap = snapshot.get("payload") as? Map<*, *>
                    val decoded = if (payloadMap != null) {
                        mapToAppState(payloadMap)
                    } else {
                        null
                    }
                    decoded?.let {
                        WorkspaceSnapshot(
                            state = mergeWithDefaults(it),
                            fromCache = snapshot.metadata.isFromCache,
                            hasPendingWrites = snapshot.metadata.hasPendingWrites(),
                        )
                    }
                }
            }
            .catch { err ->
                if (err is CancellationException) throw err
                val rootCause = generateSequence(err) { it.cause }
                    .firstOrNull { it is FirebaseFirestoreException } as? FirebaseFirestoreException
                handleFirestoreError(rootCause ?: err, OperationType.GET, "workspaces/$uid")
                emit(null)
            }
    }

    suspend fun loadLocalCache(): AppState? {
        return try {
            val raw = appContext.stclDataStore.data.first()[cacheKey] ?: return null
            mergeWithDefaults(json.decodeFromString(AppState.serializer(), raw))
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveLocalCache(state: AppState) {
        try {
            val encoded = json.encodeToString(AppState.serializer(), state)
            appContext.stclDataStore.edit { prefs ->
                prefs[cacheKey] = encoded
            }
        } catch (_: Exception) {
            // Best effort local cache
        }
    }

    suspend fun saveWorkspace(state: AppState): Result<Unit> {
        return try {
            val payloadMap = appStateToMap(state)
            val existing = workspaceRef.get().await()
            if (existing.exists()) {
                val createdAtValue = existing.getTimestamp("createdAt")
                val ownerIdValue = existing.getString("ownerId") ?: uid
                if (createdAtValue != null && ownerIdValue == uid) {
                    workspaceRef.update(
                        mapOf(
                            "version" to 1,
                            "darkMode" to state.settings.darkMode,
                            "payload" to payloadMap,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } else {
                    workspaceRef.set(
                        mapOf(
                            "ownerId" to uid,
                            "version" to 1,
                            "darkMode" to state.settings.darkMode,
                            "payload" to payloadMap,
                            "createdAt" to (createdAtValue ?: FieldValue.serverTimestamp()),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            } else {
                workspaceRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "version" to 1,
                        "darkMode" to state.settings.darkMode,
                        "payload" to payloadMap,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            saveLocalCache(state)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "workspaces/$uid")
            Result.failure(e)
        }
    }

    suspend fun ensureUserProfile(user: FirebaseUser, darkMode: Boolean, biometricEnabled: Boolean): Result<Unit> {
        return try {
            val existing = userProfileRef.get().await()
            val defaultRole = if (BusinessRules.isSuperAdminEmail(user.email) && user.isEmailVerified) {
                UserRoles.SUPER_ADMIN
            } else {
                UserRoles.OPERATIONS_USER
            }
            val safeName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore('@')
                ?: "STCL User").take(120)

            if (!existing.exists()) {
                userProfileRef.set(
                    mapOf(
                        "uid" to uid,
                        "displayName" to safeName,
                        "role" to defaultRole,
                        "department" to "Executive & Operations",
                        "designation" to if (defaultRole == UserRoles.SUPER_ADMIN) "Managing Director" else "Team Member",
                        "darkMode" to darkMode,
                        "biometricEnabled" to biometricEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                userProfileRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "darkMode" to darkMode,
                        "biometricEnabled" to biometricEnabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    private fun appStateToMap(state: AppState): Map<String, Any> {
        val elem = json.encodeToJsonElement(AppState.serializer(), state)
        val raw = jsonElementToFirestore(elem)
        @Suppress("UNCHECKED_CAST")
        return (raw as? Map<String, Any>) ?: emptyMap()
    }

    private fun jsonElementToFirestore(element: JsonElement): Any? {
        return when (element) {
            is JsonNull -> null
            is JsonPrimitive -> {
                if (element.isString) {
                    element.content
                } else {
                    element.booleanOrNull
                        ?: element.longOrNull
                        ?: element.doubleOrNull
                        ?: element.content
                }
            }
            is JsonArray -> element.mapNotNull { jsonElementToFirestore(it) }
            is JsonObject -> buildMap<String, Any> {
                for ((k, v) in element) {
                    val converted = jsonElementToFirestore(v)
                    if (converted != null) {
                        put(k, converted)
                    }
                }
            }
        }
    }

    private fun mapToAppState(map: Map<*, *>): AppState? {
        return try {
            val jsonObj = anyToJsonElement(map)
            json.decodeFromJsonElement(AppState.serializer(), jsonObj)
        } catch (_: Exception) {
            null
        }
    }

    private fun anyToJsonElement(value: Any?): JsonElement {
        return when (value) {
            null -> JsonNull
            is Boolean -> JsonPrimitive(value)
            is Number -> JsonPrimitive(value)
            is String -> JsonPrimitive(value)
            is List<*> -> JsonArray(value.map { anyToJsonElement(it) })
            is Map<*, *> -> JsonObject(
                value.entries
                    .filter { it.key is String }
                    .associate { (k, v) -> (k as String) to anyToJsonElement(v) }
            )
            else -> JsonPrimitive(value.toString())
        }
    }

    companion object {
        fun mergeWithDefaults(candidate: AppState): AppState {
            val seed = SeedData.createInitialState()
            if (candidate.tenders.isEmpty() && candidate.transactions.isEmpty() && candidate.projects.isEmpty()) {
                return seed
            }
            val hasSuperAdmin = candidate.users.any { BusinessRules.isSuperAdminEmail(it.email) }
            val normalizedUsers = when {
                candidate.users.isEmpty() -> seed.users
                hasSuperAdmin -> candidate.users
                else -> listOf(seed.users.first()) + candidate.users
            }
            val normalizedRecipients = candidate.settings.weeklyRecipients.ifEmpty {
                seed.settings.weeklyRecipients
            }
            return candidate.copy(
                users = normalizedUsers,
                rfpPlans = candidate.rfpPlans.ifEmpty { seed.rfpPlans },
                settings = candidate.settings.copy(weeklyRecipients = normalizedRecipients),
            )
        }
    }
}
