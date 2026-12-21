package io.github.yrmuq.utaru.mobile.ui

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.yrmuq.utaru.mobile.R
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.launch

@Composable
fun BiometricLockScreen(
    repo: UtaruRepository,
    onUnlockRequest: () -> Unit,
) {
    val t = repo.i18n
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 2.dp,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
                Text(t(2007), style = MaterialTheme.typography.titleLarge)
                Text(
                    t(2008),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalUtaruColors.current.subtleText,
                )
                Spacer(Modifier.height(6.dp))
                Button(onClick = onUnlockRequest, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t(2009))
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    state: AppUiState,
    repo: UtaruRepository,
) {
    val t = repo.i18n
    val scope = rememberCoroutineScope()
    val extra = LocalUtaruColors.current

    var serverUrl by remember { mutableStateOf(state.activeServer?.baseUrl.orEmpty()) }
    var deviceName by remember { mutableStateOf(Build.MODEL?.takeIf { it.isNotBlank() } ?: "Android") }
    var username by remember { mutableStateOf(state.activeServer?.username.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var setupCode by remember { mutableStateOf("") }
    var totpCode by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showTotp by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_utaru_logo),
                    contentDescription = "Utaru",
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                )
                Column {
                    Text(t(620), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "HTTPS / WSS · API v1",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.subtleText,
                    )
                }
            }

            if (state.servers.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().border(1.dp, extra.border, RoundedCornerShape(16.dp)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(t(2014), style = MaterialTheme.typography.labelLarge, color = extra.subtleText)
                        state.servers.forEach { srv ->
                            val active = srv.id == state.activeServer?.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else extra.surfaceRaised)
                                    .clickable {
                                        repo.selectServer(srv.id)
                                        serverUrl = srv.baseUrl
                                        username = srv.username
                                        hint = null
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(srv.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                    Text(srv.baseUrl, style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                                }
                                IconButton(onClick = { repo.removeServer(srv.id) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Delete, contentDescription = t(29), tint = extra.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, extra.border, RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = {
                            serverUrl = it
                            hint = null
                        },
                        label = { Text(t(2001)) },
                        placeholder = { Text("https://utaru.example.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    )

                    HorizontalDivider(color = extra.border.copy(alpha = 0.7f))

                    OutlinedTextField(
                        value = deviceName,
                        onValueChange = { deviceName = it },
                        label = { Text(t(2002)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text(t(581)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(t(583)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null,
                                )
                            }
                        },
                    )
                    if (state.setupRequired) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text(t(621)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (state.setupCodeRequired) {
                            OutlinedTextField(
                                value = setupCode,
                                onValueChange = { setupCode = it },
                                label = { Text(t(700)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (!state.setupRequired && (showTotp || state.error?.contains("UTR-552") == true)) {
                        OutlinedTextField(
                            value = totpCode,
                            onValueChange = { totpCode = it },
                            label = { Text(t(623)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (!state.error.isNullOrBlank()) {
                        Text(
                            text = state.error,
                            color = extra.danger,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(extra.danger.copy(alpha = 0.12f))
                                .padding(10.dp),
                        )
                    }

                    if (!hint.isNullOrBlank()) {
                        Text(
                            text = hint.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Button(
                        onClick = {
                            hint = null
                            scope.launch {
                                val status = repo.checkAuthStatus(serverUrl) ?: return@launch
                                if (status.setupRequired) {
                                    if (confirmPassword.isBlank()) {
                                        hint = t(621)
                                        return@launch
                                    }
                                    if (password != confirmPassword) {
                                        repo.setError(t(621))
                                        return@launch
                                    }
                                    if (status.setupCodeRequired && setupCode.isBlank()) {
                                        hint = t(700)
                                        return@launch
                                    }
                                } else if (status.totpEnabled && totpCode.isBlank()) {
                                    showTotp = true
                                    hint = t(623)
                                    return@launch
                                }
                                val ok = repo.signInOrSetup(
                                    rawUrl = serverUrl,
                                    label = "",
                                    username = username.trim(),
                                    password = password,
                                    deviceName = deviceName.trim().ifBlank { "Android" },
                                    setupMode = status.setupRequired,
                                    setupCode = setupCode.trim().takeIf { it.isNotEmpty() },
                                    totpCode = totpCode.trim().takeIf { it.isNotEmpty() },
                                )
                                if (!ok && repo.ui.value.error?.contains("UTR-552") == true) {
                                    showTotp = true
                                }
                            }
                        },
                        enabled = !state.busy && serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        if (state.busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text(if (state.setupRequired) t(2004) else t(37))
                        }
                    }
                }
            }

            // Language selector on sign-in screen (matches web auth gate footer)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("auto" to t(4), "en" to t(392), "ru" to t(393)).forEach { (code, label) ->
                    FilterChip(
                        selected = state.language == code,
                        onClick = { repo.updateLanguage(code) },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
}
