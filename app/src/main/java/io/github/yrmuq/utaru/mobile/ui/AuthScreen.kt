package io.github.yrmuq.utaru.mobile.ui

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        UtaruPanelCard(
            modifier = Modifier.widthIn(max = 360.dp),
            cornerRadius = 12.dp,
            contentPadding = PaddingValues(20.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = p.link, modifier = Modifier.size(36.dp))
                Text(t(2007), style = MaterialTheme.typography.titleMedium, color = winInk.fg)
                Text(t(2008), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                Spacer(Modifier.height(4.dp))
                UtaruActionButton(
                    onClick = onUnlockRequest,
                    accent = true,
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(vertical = 10.dp),
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(t(2009), style = MaterialTheme.typography.labelLarge)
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
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    var serverUrl by remember(state.addingServer, state.activeServer?.id) {
        mutableStateOf(if (state.addingServer) "" else state.activeServer?.baseUrl.orEmpty())
    }
    var deviceName by remember { mutableStateOf(Build.MODEL?.takeIf { it.isNotBlank() } ?: "Android") }
    var username by remember(state.addingServer, state.activeServer?.id) {
        mutableStateOf(if (state.addingServer) "" else state.activeServer?.username.orEmpty())
    }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var setupCode by remember { mutableStateOf("") }
    var totpCode by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showTotp by remember { mutableStateOf(false) }
    var showLangMenu by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.servers.isNotEmpty() && !state.addingServer) {
                UtaruPanelCard(cornerRadius = 10.dp, contentPadding = PaddingValues(12.dp)) {
                    Text(t(2014), style = MaterialTheme.typography.labelMedium, color = winInk.muted)
                    state.servers.forEach { srv ->
                        val active = srv.id == state.activeServer?.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) p.selected else p.buttons)
                                .border(1.dp, p.border, RoundedCornerShape(6.dp))
                                .clickable {
                                    repo.selectServer(srv.id)
                                    serverUrl = srv.baseUrl
                                    username = srv.username
                                    showTotp = false
                                    totpCode = ""
                                    hint = null
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(srv.label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = if (active) p.selectedInk.fg else p.buttonsInk.fg)
                                Text(srv.baseUrl, style = MaterialTheme.typography.labelSmall, color = if (active) p.selectedInk.muted else p.buttonsInk.muted)
                            }
                            UtaruIconBtn(onClick = { repo.removeServer(srv.id) }, size = 26.dp) {
                                Icon(Icons.Rounded.Delete, contentDescription = t(29), tint = p.error, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }

            // Main .web-auth-card
            UtaruPanelCard(cornerRadius = 12.dp, contentPadding = PaddingValues(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_utaru_logo),
                        contentDescription = "Utaru",
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                    )
                    Text(
                        text = if (state.setupRequired) t(619) else t(620),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = winInk.fg,
                    )
                }

                LabeledAuthField(t(2001)) {
                    UtaruInputField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it; hint = null },
                        placeholder = "https://utaru.example.com",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            autoCorrectEnabled = false,
                            capitalization = KeyboardCapitalization.None,
                        ),
                    )
                }

                LabeledAuthField(t(2002)) {
                    UtaruInputField(
                        value = deviceName,
                        onValueChange = { deviceName = it },
                    )
                }

                LabeledAuthField(t(581)) {
                    UtaruInputField(
                        value = username,
                        onValueChange = { username = it },
                        keyboardOptions = KeyboardOptions(
                            autoCorrectEnabled = false,
                            capitalization = KeyboardCapitalization.None,
                        ),
                    )
                }

                LabeledAuthField(t(583)) {
                    UtaruInputField(
                        value = password,
                        onValueChange = { password = it },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false,
                            capitalization = KeyboardCapitalization.None,
                        ),
                        trailing = {
                            UtaruIconBtn(onClick = { showPassword = !showPassword }, size = 24.dp) {
                                Icon(
                                    if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showPassword) t(738) else t(737),
                                    tint = p.inputInk.muted,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        },
                    )
                }

                if (state.setupRequired) {
                    LabeledAuthField(t(621)) {
                        UtaruInputField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                autoCorrectEnabled = false,
                                capitalization = KeyboardCapitalization.None,
                            ),
                        )
                    }
                    if (state.setupCodeRequired) {
                        LabeledAuthField(t(700)) {
                            UtaruInputField(
                                value = setupCode,
                                onValueChange = { setupCode = it },
                                keyboardOptions = KeyboardOptions(
                                    autoCorrectEnabled = false,
                                    capitalization = KeyboardCapitalization.None,
                                ),
                            )
                        }
                    }
                }

                if (!state.setupRequired && (showTotp || state.error?.contains("UTR-552") == true)) {
                    LabeledAuthField(t(623)) {
                        UtaruInputField(
                            value = totpCode,
                            onValueChange = { totpCode = it },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                autoCorrectEnabled = false,
                            ),
                        )
                    }
                }

                if (!state.error.isNullOrBlank()) {
                    Text(state.error, style = MaterialTheme.typography.bodySmall, color = p.error)
                }
                if (!hint.isNullOrBlank()) {
                    Text(hint.orEmpty(), style = MaterialTheme.typography.bodySmall, color = p.link)
                }

                LocalNetworkPermissionRow(label = t(2065))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UtaruActionButton(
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
                                        repo.setError(t(622))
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
                        accent = true,
                        modifier = Modifier.fillMaxWidth(),
                        padding = PaddingValues(vertical = 8.dp, horizontal = 12.dp),
                    ) {
                        if (state.busy) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = p.accentInk.fg)
                        } else {
                            Text(
                                if (state.setupRequired) t(299) else t(37),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Footer row: optional Back (when adding a second server) + language selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.addingServer) {
                        UtaruActionButton(onClick = { repo.cancelAddServerMode() }) {
                            Text(t(12), style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    val langLabel = when (state.language) {
                        "en" -> t(392)
                        "ru" -> t(393)
                        else -> t(4)
                    }
                    UtaruPillDropdown(
                        selectedLabel = langLabel,
                        options = listOf("auto" to t(4), "en" to t(392), "ru" to t(393)),
                        selectedValue = state.language,
                        onSelect = { repo.updateLanguage(it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledAuthField(label: String, content: @Composable () -> Unit) {
    val winInk = LocalUtaruColors.current.windowInk
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = winInk.fg)
        content()
    }
}
