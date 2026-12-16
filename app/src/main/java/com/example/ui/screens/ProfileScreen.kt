package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.UserSettingsRecord
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusBanner
import com.example.ui.components.TrackStackPageTopBar
import com.example.ui.theme.CoralRed
import com.example.ui.theme.LocalTrackStackColors
import com.example.ui.viewmodel.TrackStackUiState
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    state: TrackStackUiState,
    onBackToHome: () -> Unit,
    onUpdateProfile: (fullName: String, university: String, course: String, currency: String, pocketMoney: Double) -> Unit,
    onToggleTheme: () -> Unit,
    onUpdateSettings: (UserSettingsRecord) -> Unit,
    onUpdatePassword: (String) -> Unit,
    onSignOut: () -> Unit,
    onClearBanner: () -> Unit
) {
    val profile = state.bundle?.profile
    val settings = state.bundle?.settings
    val extra = LocalTrackStackColors.current

    var fullName by remember { mutableStateOf("") }
    var university by remember { mutableStateOf("") }
    var course by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("₹") }
    var pocketMoney by remember { mutableStateOf("") }
    var showPasswordDialog by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        if (profile != null) {
            fullName = profile.fullName
            university = profile.university
            course = profile.course
            currency = profile.currencySymbol.ifBlank { "₹" }
            pocketMoney = if (profile.monthlyPocketMoney > 0) profile.monthlyPocketMoney.roundToInt().toString() else ""
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TrackStackPageTopBar(title = "Profile & Settings", onBackToHome = onBackToHome) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.bannerMessage != null) {
                item {
                    StatusBanner(
                        message = state.bannerMessage,
                        isError = state.bannerIsError,
                        onDismiss = onClearBanner
                    )
                }
            }

            item {
                GlassCard(highlightGradient = true) {
                    Text("Student Profile", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = profile?.email?.ifBlank { state.userEmail } ?: state.userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.subtleText
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = university,
                        onValueChange = { university = it },
                        label = { Text("College / University") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = course,
                        onValueChange = { course = it },
                        label = { Text("Course / Major") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pocketMoney,
                        onValueChange = { pocketMoney = it },
                        label = { Text("Default Monthly Pocket Money ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Currency", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("₹", "$", "€", "£").forEach { sym ->
                            FilterChip(
                                selected = currency == sym,
                                onClick = { currency = sym },
                                label = { Text(sym) }
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    GradientPrimaryButton(
                        text = "Save Profile",
                        icon = Icons.Rounded.Save,
                        enabled = !state.isActionBusy,
                        onClick = {
                            onUpdateProfile(
                                fullName,
                                university,
                                course,
                                currency,
                                pocketMoney.toDoubleOrNull() ?: 0.0
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "save_profile_button"
                    )
                }
            }

            item {
                GlassCard {
                    Text("Appearance & Preferences", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Dark Navy Mode", style = MaterialTheme.typography.titleSmall)
                            Text("Switch between Dark Navy and Crisp Light mode", style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                        }
                        Switch(
                            checked = state.darkMode,
                            onCheckedChange = { onToggleTheme() },
                            modifier = Modifier.testTag("settings_theme_switch")
                        )
                    }
                    if (settings != null) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Smart Budget Alerts", style = MaterialTheme.typography.titleSmall)
                                Text("Notify at 50%, 75%, 90%, and 100% thresholds", style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                            }
                            Switch(
                                checked = settings.alertsEnabled,
                                onCheckedChange = { onUpdateSettings(settings.copy(alertsEnabled = it)) }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Allow Essentials on No-Spend Days", style = MaterialTheme.typography.titleSmall)
                                Text("Education, Bills & Health do not break streaks", style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                            }
                            Switch(
                                checked = settings.allowEssentialNoSpend,
                                onCheckedChange = { onUpdateSettings(settings.copy(allowEssentialNoSpend = it)) }
                            )
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Text("Account Security", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showPasswordDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.LockReset, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Change Password")
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralRed),
                        modifier = Modifier.fillMaxWidth().testTag("logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Log Out")
                    }
                }
            }
        }
    }

    if (showPasswordDialog) {
        var newPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Update Password") },
            text = {
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = { Text("New Password (min 6 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdatePassword(newPass)
                    showPasswordDialog = false
                }) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text("Cancel") }
            }
        )
    }
}
