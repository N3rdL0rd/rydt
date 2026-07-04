package xyz.n3rdl0rd.rydt.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import xyz.n3rdl0rd.rydt.data.TokenStore

@Composable
fun LoginScreen(
    tokenStore: TokenStore,
    onLoggedIn: () -> Unit,
) {
    var tokenInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Remember Your Damn Turn", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
        Text(
            "Paste your PYDT client token from your profile page on playyourdamnturn.com",
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        )

        OutlinedTextField(
            value = tokenInput,
            onValueChange = { tokenInput = it; error = null },
            label = { Text("Client token") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        error?.let {
            Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
        }

        Button(
            onClick = {
                loading = true
                error = null
                scope.launch {
                    try {
                        // Validate using the pasted token directly, without persisting until confirmed valid.
                        val api = xyz.n3rdl0rd.rydt.data.ApiClient.create { tokenInput }
                        api.steamProfile()
                        tokenStore.setToken(tokenInput)
                        onLoggedIn()
                    } catch (e: Exception) {
                        error = "Couldn't validate token: ${e.message ?: "unknown error"}"
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = tokenInput.isNotBlank() && !loading,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp))
            }
            Text(if (loading) "Validating..." else "Log in")
        }
    }
}
