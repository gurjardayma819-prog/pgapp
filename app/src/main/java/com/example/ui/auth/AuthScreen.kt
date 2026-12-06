package com.example.ui.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.repository.AuthHelper
import com.example.ui.components.PgVisitingCardBanner
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.LocalThemePalette
import com.example.ui.theme.TileAmber
import com.example.ui.theme.TileAmberBg
import com.example.ui.theme.TileIndigo
import com.example.ui.theme.TileIndigoBg
import com.example.ui.theme.TileRose
import com.example.ui.theme.TileRoseBg
import com.example.ui.theme.TileTeal
import com.example.ui.theme.TileTealBg
import kotlinx.coroutines.delay

enum class LoginIntentMode {
    STUDENT,
    ADMIN,
    REGISTER
}

@Composable
fun DivyanshiSplashScreen(onFinished: () -> Unit) {
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.84f) }
    val copy = AppCopy.get(LocalAppLanguage.current)
    val palette = LocalThemePalette.current

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(650, easing = FastOutSlowInEasing))
        scale.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        delay(600)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        palette.primary,
                        palette.secondary
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .alpha(alpha.value)
                .scale(scale.value)
                .padding(24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                shadowElevation = 12.dp,
                color = Color.White,
                modifier = Modifier.size(124.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_divyanshi_icon_1796577826859),
                    contentDescription = "Divyanshi Girls PG Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = copy.pgName,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.22f)
            ) {
                Text(
                    text = copy.tagline,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun AuthScreen(
    language: AppLanguage,
    isDarkTheme: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onAuthSuccessWithIntent: (LoginIntentMode) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var activeMode by remember { mutableStateOf<LoginIntentMode?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val copy = AppCopy.get(language)
    val palette = LocalThemePalette.current

    fun startSignIn(mode: LoginIntentMode) {
        errorMessage = null
        isLoading = true
        activeMode = mode
        AuthHelper.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccessWithIntent(mode)
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
                errorMessage = "Sign-in cancelled. Pick a Google account to continue."
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Vibrant Top Gradient App Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(colors = listOf(palette.primary, palette.secondary)),
                        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
                    )
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Colorful Theme Picker Pill
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onOpenThemePicker)
                                .testTag("welcome_theme_picker")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Palette, contentDescription = "Themes", tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(palette.title, color = Color.White, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onToggleLanguage)
                                    .testTag("welcome_language_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Translate, contentDescription = "Language", tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (language == AppLanguage.ENGLISH) "हिन्दी" else "EN", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Spacer(Modifier.width(4.dp))
                            IconButton(onClick = onToggleDarkTheme, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = "Theme mode",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            shadowElevation = 6.dp,
                            color = Color.White,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_divyanshi_icon_1796577826859),
                                contentDescription = "Divyanshi Girls PG Emblem",
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(copy.pgName, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(copy.tagline, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.92f))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Official Visiting Card at Opening (with Call 9799717929 & Instagram link)
                PgVisitingCardBanner()

                Spacer(Modifier.height(14.dp))

                // Colorful Feature Strip
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeatureChip(Icons.Default.NotificationsActive, "Fee Alerts", TileRose, TileRoseBg)
                    FeatureChip(Icons.Default.Payments, "UPI Receipts", TileTeal, TileTealBg)
                    FeatureChip(Icons.Default.RestaurantMenu, "Food Menu", TileAmber, TileAmberBg)
                    FeatureChip(Icons.Default.Security, "KYC Vault", TileIndigo, TileIndigoBg)
                }

                Spacer(Modifier.height(16.dp))

                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Text(errorMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                    }
                }

                // Button 1: Student Login
                Button(
                    onClick = { startSignIn(LoginIntentMode.STUDENT) },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = Color.White),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("student_login_button")
                ) {
                    if (isLoading && activeMode == LoginIntentMode.STUDENT) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Person, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(copy.studentLogin, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Button 2: Admin Login
                Button(
                    onClick = { startSignIn(LoginIntentMode.ADMIN) },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.secondary, contentColor = Color.White),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("admin_login_button")
                ) {
                    if (isLoading && activeMode == LoginIntentMode.ADMIN) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(copy.adminLogin, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Clear Admin Access Helper Card
                Surface(
                    color = palette.lightSecondaryContainer.copy(alpha = 0.75f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Admin Panel Access",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF23182B)
                            )
                            Text(
                                text = "Tap 'Admin Login' & choose Owner Google ID: ${AuthHelper.BOOTSTRAP_ADMIN_EMAIL}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF4A3B58)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                TextButton(
                    onClick = { startSignIn(LoginIntentMode.REGISTER) },
                    enabled = !isLoading,
                    modifier = Modifier.height(48.dp).testTag("new_student_register_button")
                ) {
                    if (isLoading && activeMode == LoginIntentMode.REGISTER) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = copy.newStudentRegister,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureChip(icon: ImageVector, label: String, fg: Color, bg: Color) {
    Surface(color = bg, shape = CircleShape) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, color = fg, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AccountSuspendedScreen(email: String, onSignOut: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 420.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Block, contentDescription = "Suspended", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                Text("Account Suspended", style = MaterialTheme.typography.headlineSmall)
                Text("Access for $email has been paused by Divyanshi Girls PG Admin.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("suspended_sign_out_button")) {
                    Text("Sign Out")
                }
            }
        }
    }
}
