package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.data.local.AppUserSettings
import com.example.data.remote.FirebaseAvailability
import com.example.domain.model.BrandConstants
import com.example.domain.security.InviteCodeAttemptLimiter
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.SiteProgressThemeTokens
import com.example.ui.theme.VectorLetterALogo
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val AUTH_TAG = "AuthScreen"

@Composable
fun AuthScreen(
    settings: AppUserSettings,
    limiter: InviteCodeAttemptLimiter = remember { InviteCodeAttemptLimiter() },
    isCloudConfigured: Boolean = FirebaseAvailability.isAvailable(),
    onToggleQuickTheme: () -> Unit = {},
    onToggleHighContrast: () -> Unit = {},
    onGoogleAuthSuccess: (pendingCode: String?) -> Unit,
    onDirectCodeAuth: (code: String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showCodeEntry by remember { mutableStateOf(false) }
    var inviteCode by remember { mutableStateOf("") }
    var lockoutRemainingSec by remember { mutableIntStateOf(limiter.remainingLockoutSeconds()) }

    val scheme = MaterialTheme.colorScheme
    val brand = SiteProgressThemeTokens.colors

    LaunchedEffect(lockoutRemainingSec) {
        if (lockoutRemainingSec > 0) {
            delay(1000L)
            lockoutRemainingSec = limiter.remainingLockoutSeconds()
        }
    }

    val bgBrush = if (brand.isDark) {
        Brush.verticalGradient(listOf(brand.deepSlate, brand.midnightSlate, brand.abyssSlate))
    } else {
        Brush.verticalGradient(listOf(scheme.background, scheme.surface, scheme.background))
    }

    Scaffold { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .padding(innerPadding)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleHighContrast,
                    border = BorderStroke(
                        width = if (brand.isHighContrast) 2.dp else 1.dp,
                        color = scheme.outline
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (brand.isHighContrast) scheme.primaryContainer else scheme.surface,
                        contentColor = if (brand.isHighContrast) scheme.onPrimaryContainer else scheme.onSurface
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("auth_high_contrast_button")
                ) {
                    Icon(Icons.Rounded.Contrast, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تباين الشمس", fontWeight = FontWeight.Bold)
                }
                IconButton(
                    onClick = onToggleQuickTheme,
                    modifier = Modifier.testTag("auth_theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (brand.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "تبديل المظهر فاتح / داكن",
                        tint = scheme.primary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(Modifier.height(42.dp))

                Column(
                    modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VectorLetterALogo(size = 98.dp, animated = true)

                    Text(
                        text = settings.appTitle,
                        fontFamily = ArefRuqaaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        color = brand.onHeroContainer,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        color = brand.heroChipBg,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(if (brand.isHighContrast) 1.5.dp else 1.dp, brand.gold.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = settings.clientName,
                                fontFamily = ArefRuqaaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                                lineHeight = 32.sp,
                                color = brand.warmAmber,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("auth_client_calligraphic_title")
                            )
                            Text(
                                text = settings.officeName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = scheme.surface),
                        border = BorderStroke(if (brand.isHighContrast) 2.dp else 1.dp, brand.gold.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (!isCloudConfigured) {
                                Surface(
                                    color = scheme.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_offline_mode_banner")
                                ) {
                                    Text(
                                        text = "الوضع المحلي مفعّل (إعدادات السحابة غير مدمجة في هذا الإصدار). فعّل Google Services للمزامنة الحية أو استخدم الكود.",
                                        color = scheme.onSecondaryContainer,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    isLoading = true
                                    errorMsg = null
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSuccess = {
                                            isLoading = false
                                            val codeToBind = inviteCode.trim().takeIf { showCodeEntry && it.isNotBlank() }
                                            onGoogleAuthSuccess(codeToBind)
                                        },
                                        onError = {
                                            isLoading = false
                                            errorMsg = it
                                        },
                                        onCancelled = { isLoading = false }
                                    )
                                },
                                enabled = !isLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.primary,
                                    contentColor = scheme.onPrimary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("google_signin_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = scheme.onPrimary,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = "Google Sign In")
                                    Spacer(Modifier.size(8.dp))
                                    Text("تسجيل الدخول بحساب Google", fontWeight = FontWeight.Bold)
                                }
                            }

                            OutlinedButton(
                                onClick = { showCodeEntry = !showCodeEntry },
                                border = BorderStroke(1.2.dp, scheme.outline),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.onSurface),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("other_auth_methods_button")
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = "الدخول بالكود")
                                Spacer(Modifier.size(8.dp))
                                Text("الدخول بالكود", fontWeight = FontWeight.SemiBold)
                            }

                        AnimatedVisibility(visible = showCodeEntry) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "أدخل كود الدعوة الممنوح لك من مدير المشروع.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = inviteCode,
                                    onValueChange = { inviteCode = it.uppercase().trim() },
                                    label = { Text("كود الدعوة") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_invite_code_input")
                                )
                                if (lockoutRemainingSec > 0) {
                                    Text(
                                        text = "تم تجاوز الحد الأقصى للمحاولات. يرجى الانتظار $lockoutRemainingSec ثانية.",
                                        color = scheme.error,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Button(
                                    onClick = {
                                        val clean = inviteCode.trim()
                                        if (clean.isBlank()) {
                                            errorMsg = "أدخل كود الدعوة أولاً"
                                            return@Button
                                        }
                                        onDirectCodeAuth(clean)
                                    },
                                    enabled = inviteCode.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = scheme.secondary,
                                        contentColor = scheme.onSecondary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("direct_code_enter_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                                    Spacer(Modifier.size(8.dp))
                                    Text("دخول فوري بالكود (للمعاينة والموقع)", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val clean = inviteCode.trim()
                                        if (clean.isBlank()) {
                                            errorMsg = "أدخل كود الدعوة أولاً"
                                            return@OutlinedButton
                                        }
                                        lockoutRemainingSec = limiter.remainingLockoutSeconds()
                                        if (lockoutRemainingSec > 0) {
                                            errorMsg = "المحاولات مؤجلة لمدة $lockoutRemainingSec ثانية"
                                            return@OutlinedButton
                                        }
                                        isLoading = true
                                        errorMsg = null
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onSuccess = {
                                                isLoading = false
                                                onGoogleAuthSuccess(clean)
                                            },
                                            onError = {
                                                isLoading = false
                                                errorMsg = it
                                            },
                                            onCancelled = { isLoading = false }
                                        )
                                    },
                                    enabled = !isLoading && inviteCode.isNotBlank() && lockoutRemainingSec == 0,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("enter_with_code_button")
                                ) {
                                    Icon(Icons.Rounded.Key, contentDescription = null)
                                    Spacer(Modifier.size(8.dp))
                                    Text("ربط وتفعيل الكود عبر Google", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                            if (!errorMsg.isNullOrBlank()) {
                                Surface(
                                    color = scheme.error.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = errorMsg!!,
                                        color = scheme.error,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Footer Credits (Creation / Eng. Amr Hussein Eissa / Phone)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = brand.heroChipBg,
                    border = BorderStroke(if (brand.isHighContrast) 1.5.dp else 1.dp, brand.gold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .widthIn(max = 540.dp)
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .testTag("auth_footer_credits")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = BrandConstants.CREATED_BY_LABEL,
                            style = MaterialTheme.typography.labelMedium,
                            color = brand.warmAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = settings.engineerCredit,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = settings.contactPhone,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

private fun resolveGoogleWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    onCancelled: () -> Unit
) {
    val firebaseAuth = FirebaseAvailability.safeAuth()
    if (firebaseAuth == null) {
        onError("خدمات السحابة غير مفعّلة في هذا البناء (google-services.json غير مدمج). استخدم الدخول بالكود.")
        return
    }
    val clientId = resolveGoogleWebClientId(context)
    if (clientId == null) {
        onError("إعداد Google Sign-In غير متوفر (default_web_client_id)")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val activity = context as? Activity
                ?: throw IllegalStateException("يتطلب تسجيل الدخول Activity ساري")
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                firebaseAuth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onSuccess()
            } else {
                onError("نوع الاعتماد غير متوافق مع Google")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            onCancelled()
        } catch (e: NoCredentialException) {
            Log.w(AUTH_TAG, "No Google credentials found on device: ${e.message}", e)
            onError("لم يُعثر على حساب Google مضاف على هذا الجهاز. أضف حساب Google في إعدادات الهاتف أو استخدم الدخول بالكود.")
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onError(e.localizedMessage ?: "فشل تسجيل الدخول بحساب Google")
        }
    }
}
