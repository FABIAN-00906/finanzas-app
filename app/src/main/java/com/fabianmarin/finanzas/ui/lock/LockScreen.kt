package com.fabianmarin.finanzas.ui.lock

import android.content.Context
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationRequest.Biometric.Fallback
import androidx.biometric.AuthenticationResult
import androidx.biometric.AuthenticationResultCallback
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.ui.components.RendiLogo
import com.fabianmarin.finanzas.ui.components.pressFeedback

/** True si el dispositivo tiene huella, rostro o PIN configurado para proteger la app. */
fun canUseAppLock(context: Context): Boolean =
    BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK or DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS

/** Pantalla que tapa la app hasta que el usuario se identifica. Abre el diálogo del sistema sola. */
@Composable
fun LockScreen(onUnlock: () -> Unit, modifier: Modifier = Modifier) {
    var message by remember { mutableStateOf<String?>(null) }
    val launcher = rememberAuthenticationLauncher(
        resultCallback = object : AuthenticationResultCallback {
            override fun onAuthResult(result: AuthenticationResult) {
                when (result) {
                    is AuthenticationResult.Success -> onUnlock()
                    is AuthenticationResult.Error -> message = result.errString.toString()
                    else -> Unit
                }
            }
        },
    )
    val request = remember { AuthenticationRequest.biometricRequest(title = "Desbloquear Rendi", Fallback.DeviceCredential) {} }
    LaunchedEffect(Unit) { launcher.launch(request) }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RendiLogo(size = 88.dp)
            Spacer(Modifier.height(24.dp))
            Text("Rendi está protegido", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                message ?: "Usa tu huella, tu rostro o el PIN del celular para entrar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(32.dp))
            Button(onClick = { launcher.launch(request) }, shape = MaterialTheme.shapes.large, modifier = Modifier.pressFeedback()) {
                Icon(Icons.Filled.Fingerprint, contentDescription = null)
                Text("Desbloquear", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
