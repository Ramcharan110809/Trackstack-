package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusBanner
import com.example.ui.components.TrackStackBackground
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.LocalTrackStackColors
import com.example.ui.viewmodel.TrackStackUiState

private enum class AuthTab { Login, SignUp, ForgotPassword }

@Composable
fun AuthScreen(
    state: TrackStackUiState,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onClearBanner: () -> Unit
) {
    var activeTab by rememberSaveable { mutableStateOf(AuthTab.Login) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    TrackStackBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "TRACKSTACK",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = ElectricBlue
                        )
                        Text(
                            text = stringResource(R.string.tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalTrackStackColors.current.subtleText
                        )
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("auth_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (state.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Switch theme"
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_trackstack_welcome_1797233173518),
                        contentDescription = "TrackStack student finance artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xCC070B19))
                                )
                            )
                            .padding(16.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column {
                            Text(
                                text = "Master your campus budget",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Real-time Supabase sync • OCR Receipts • Voice Entry • AI Coach",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD5E1FF)
                            )
                        }
                    }
                }

                if (!state.isSupabaseConfigured) {
                    StatusBanner(
                        message = "${stringResource(R.string.supabase_not_configured_title)}: ${stringResource(R.string.supabase_not_configured_body)}",
                        isError = true
                    )
                }

                AnimatedVisibility(visible = state.bannerMessage != null) {
                    state.bannerMessage?.let { msg ->
                        StatusBanner(
                            message = msg,
                            isError = state.bannerIsError,
                            onDismiss = onClearBanner
                        )
                    }
                }

                GlassCard(highlightGradient = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = activeTab == AuthTab.Login,
                            onClick = { activeTab = AuthTab.Login },
                            label = { Text("Login") },
                            modifier = Modifier.testTag("tab_login")
                        )
                        FilterChip(
                            selected = activeTab == AuthTab.SignUp,
                            onClick = { activeTab = AuthTab.SignUp },
                            label = { Text("Sign Up") },
                            modifier = Modifier.testTag("tab_signup")
                        )
                        FilterChip(
                            selected = activeTab == AuthTab.ForgotPassword,
                            onClick = { activeTab = AuthTab.ForgotPassword },
                            label = { Text("Reset") },
                            modifier = Modifier.testTag("tab_reset")
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = when (activeTab) {
                            AuthTab.Login -> "Welcome back, Student"
                            AuthTab.SignUp -> "Create your TrackStack account"
                            AuthTab.ForgotPassword -> "Reset your password"
                        },
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when (activeTab) {
                            AuthTab.Login -> "Sign in with your Supabase student credentials."
                            AuthTab.SignUp -> "Your financial records are secured with Row Level Security."
                            AuthTab.ForgotPassword -> "We will email you a secure password recovery link."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalTrackStackColors.current.subtleText
                    )

                    Spacer(Modifier.height(16.dp))

                    if (activeTab == AuthTab.SignUp) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("Full Name") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_name_input")
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Student Email") },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input")
                    )

                    if (activeTab != AuthTab.ForgotPassword) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input")
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    if (state.isActionBusy) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = ElectricPurple,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    } else {
                        GradientPrimaryButton(
                            text = when (activeTab) {
                                AuthTab.Login -> "Sign In to TrackStack"
                                AuthTab.SignUp -> "Create Student Account"
                                AuthTab.ForgotPassword -> "Send Recovery Email"
                            },
                            onClick = {
                                when (activeTab) {
                                    AuthTab.Login -> onSignIn(email, password)
                                    AuthTab.SignUp -> onSignUp(fullName, email, password)
                                    AuthTab.ForgotPassword -> onForgotPassword(email)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "auth_submit_button"
                        )
                    }

                    if (activeTab == AuthTab.Login) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = { activeTab = AuthTab.ForgotPassword },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Forgot password?")
                        }
                    }
                }
            }
        }
    }
}
