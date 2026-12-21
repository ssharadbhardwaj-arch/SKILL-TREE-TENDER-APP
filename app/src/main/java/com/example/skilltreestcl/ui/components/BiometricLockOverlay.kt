package com.example.skilltreestcl.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.skilltreestcl.auth.findActivity
import com.example.skilltreestcl.ui.theme.EmeraldPrimary
import com.example.skilltreestcl.util.BiometricHelper

@Composable
fun BiometricLockOverlay(
    onUnlocked: () -> Unit,
) {
    val context = LocalContext.current
    var errorMsg by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(EmeraldPrimary.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Workspace Locked",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(38.dp),
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "STCL Workspace Locked",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Verify with biometrics or device credentials to access tenders, EMD/PBG instruments, and financials.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (errorMsg.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    val activity = context.findActivity() as? FragmentActivity
                    if (activity != null && BiometricHelper.canAuthenticate(activity)) {
                        BiometricHelper.authenticate(
                            activity = activity,
                            onSuccess = {
                                errorMsg = ""
                                onUnlocked()
                            },
                            onError = { errorMsg = it },
                        )
                    } else {
                        errorMsg = "Biometric prompt unavailable on this device — unlocking."
                        onUnlocked()
                    }
                },
                modifier = Modifier
                    .height(50.dp)
                    .testTag("biometric_unlock_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("Unlock with Biometrics")
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onUnlocked,
                modifier = Modifier.testTag("biometric_bypass_button"),
            ) {
                Text("Continue without lock")
            }
        }
    }
}
