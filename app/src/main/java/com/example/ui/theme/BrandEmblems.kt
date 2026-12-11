package com.example.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.BrandConstants
import kotlinx.coroutines.delay

/**
 * Pure-vector Pivot ('P') emblem blended with "الريف المصري" horizon arcs & botanical fronds,
 * featuring an animated traveling light shimmer sweep.
 */
@Composable
fun VectorLetterALogo(
    size: Dp = 88.dp,
    animated: Boolean = true,
    modifier: Modifier = Modifier
) {
    val brand = SiteProgressThemeTokens.colors
    val infiniteTransition = if (animated) rememberInfiniteTransition(label = "pivotEmblemGlow") else null
    val pulse = infiniteTransition?.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )?.value ?: 1f

    val sweepProgress = infiniteTransition?.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lightSweep"
    )?.value ?: -1f

    val ringColors = if (brand.isHighContrast) {
        listOf(brand.deepSlate, brand.warmAmber, brand.deepSlate)
    } else {
        listOf(brand.gold, brand.warmAmber, brand.softGold, brand.gold)
    }
    val innerBg = if (brand.isHighContrast) {
        listOf(brand.pureWhite, brand.heroChipBg)
    } else {
        listOf(brand.midnightSlate, brand.deepSlate, brand.abyssSlate)
    }
    val pStrokeGrad = if (brand.isHighContrast) {
        listOf(brand.deepSlate, brand.warmAmber, brand.deepSlate)
    } else {
        listOf(brand.softGold, brand.gold, brand.warmAmber)
    }
    val leafColor = if (brand.isHighContrast) brand.gravel2Emerald else Color(0xFF10B981)
    val leafHighlight = if (brand.isHighContrast) brand.warmAmber else brand.softGold
    val centerCut = if (brand.isHighContrast) brand.pureWhite else brand.deepSlate

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.radialGradient(colors = innerBg))
            .border(
                width = if (brand.isHighContrast) 2.5.dp else 2.dp,
                brush = Brush.linearGradient(colors = ringColors),
                shape = CircleShape
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.12f)
        ) {
            val w = this.size.width
            val h = this.size.height

            // Outer surveying compass halo
            drawCircle(
                color = ringColors.first().copy(alpha = 0.34f * pulse),
                radius = w * 0.48f,
                style = Stroke(width = 1.8f)
            )
            // Al-Rife fertile horizon arc at the base
            drawArc(
                brush = Brush.horizontalGradient(listOf(leafColor.copy(alpha = 0.25f), leafColor, leafHighlight)),
                startAngle = 22f,
                sweepAngle = 136f,
                useCenter = false,
                topLeft = Offset(w * 0.08f, h * 0.14f),
                size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.80f),
                style = Stroke(width = w * 0.065f, cap = StrokeCap.Round)
            )

            // Stylized Al-Rife wheat/palm fronds cradling the right/bottom curve
            val frondBase = Offset(w * 0.62f, h * 0.82f)
            val frondRight = Path().apply {
                moveTo(frondBase.x, frondBase.y)
                quadraticTo(w * 0.88f, h * 0.68f, w * 0.86f, h * 0.42f)
                quadraticTo(w * 0.72f, h * 0.62f, frondBase.x, frondBase.y)
                close()
            }
            drawPath(path = frondRight, color = leafColor.copy(alpha = 0.88f))

            val frondInner = Path().apply {
                moveTo(w * 0.48f, h * 0.85f)
                quadraticTo(w * 0.72f, h * 0.76f, w * 0.78f, h * 0.56f)
                quadraticTo(w * 0.62f, h * 0.68f, w * 0.48f, h * 0.85f)
                close()
            }
            drawPath(path = frondInner, color = leafHighlight.copy(alpha = 0.82f))

            // Bold Pivot 'P' architectural monogram
            val pPath = Path().apply {
                moveTo(w * 0.30f, h * 0.84f)
                lineTo(w * 0.30f, h * 0.17f)
                lineTo(w * 0.56f, h * 0.17f)
                cubicTo(
                    w * 0.78f, h * 0.17f,
                    w * 0.78f, h * 0.53f,
                    w * 0.56f, h * 0.53f
                )
                lineTo(w * 0.34f, h * 0.53f)
            }
            drawPath(
                path = pPath,
                brush = Brush.linearGradient(colors = pStrokeGrad),
                style = Stroke(width = w * 0.125f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Pivot benchmark jewel inside P counter
            drawCircle(
                color = centerCut,
                radius = w * 0.068f,
                center = Offset(w * 0.52f, h * 0.35f)
            )
            drawCircle(
                color = leafHighlight.copy(alpha = pulse),
                radius = w * 0.042f,
                center = Offset(w * 0.52f, h * 0.35f)
            )

            // Animated traveling light shimmer sweep across the emblem
            if (sweepProgress in -0.35f..1.35f) {
                val beamX = w * sweepProgress
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (brand.isHighContrast) 0.55f else 0.75f),
                            brand.softGold.copy(alpha = 0.65f),
                            Color.Transparent
                        ),
                        start = Offset(beamX - w * 0.25f, 0f),
                        end = Offset(beamX + w * 0.25f, h)
                    ),
                    start = Offset(beamX - w * 0.18f, 0f),
                    end = Offset(beamX + w * 0.18f, h),
                    strokeWidth = w * 0.16f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun LuxuryLetterAEmblem(
    size: Dp = 88.dp,
    animated: Boolean = false,
    modifier: Modifier = Modifier
) {
    VectorLetterALogo(size = size, animated = animated, modifier = modifier)
}

/**
 * Calligraphic Brand Lockup Seal (for Splash, Auth, and Export headers).
 */
@Composable
fun CalligraphicBrandSeal(
    title: String,
    subtitle: String,
    badgeTag: String,
    modifier: Modifier = Modifier
) {
    val brand = SiteProgressThemeTokens.colors
    val scheme = MaterialTheme.colorScheme
    val borderBrush = Brush.horizontalGradient(
        listOf(
            brand.gold.copy(alpha = 0.5f),
            brand.warmAmber,
            brand.gold.copy(alpha = 0.5f)
        )
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = brand.heroContainer,
        border = BorderStroke(if (brand.isHighContrast) 2.dp else 1.2.dp, borderBrush),
        shadowElevation = if (brand.isHighContrast) 0.dp else 4.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(1.5.dp)
                        .background(brand.gold)
                )
                Text(
                    text = "  $badgeTag  ",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = brand.warmAmber
                )
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(1.5.dp)
                        .background(brand.gold)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                fontFamily = ArefRuqaaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = brand.onHeroContainer,
                textAlign = TextAlign.Center
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Crisp pure-vector splash screen (<= 1.8s) running session initialization in parallel.
 */
@Composable
fun LuxuryIntroSplash(
    appTitle: String = BrandConstants.APP_TITLE,
    officeName: String = BrandConstants.OFFICE_ENGLISH,
    clientName: String = BrandConstants.CLIENT_SUBTITLE,
    engineerCredit: String = BrandConstants.ENGINEER_ENGLISH,
    phone: String = BrandConstants.CONTACT_PHONE,
    initReady: Boolean = true,
    onFinished: () -> Unit
) {
    val brand = SiteProgressThemeTokens.colors
    val scheme = MaterialTheme.colorScheme
    var step1 by remember { mutableStateOf(true) }
    var step2 by remember { mutableStateOf(false) }
    var step3 by remember { mutableStateOf(false) }
    var minDurationElapsed by remember { mutableStateOf(false) }

    val emblemScale by animateFloatAsState(
        targetValue = if (step1) 1f else 0.78f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "emblemScale"
    )
    val splashProgress by animateFloatAsState(
        targetValue = if (step3) 1f else if (step2) 0.65f else 0.25f,
        animationSpec = tween(1200, easing = FastOutSlowInEasing),
        label = "splashProgress"
    )

    LaunchedEffect(Unit) {
        delay(350)
        step2 = true
        delay(350)
        step3 = true
        delay(1900)
        minDurationElapsed = true
    }

    LaunchedEffect(minDurationElapsed, initReady) {
        if (minDurationElapsed && initReady) {
            onFinished()
        }
    }

    val bgBrush = if (brand.isDark) {
        Brush.verticalGradient(listOf(brand.deepSlate, brand.abyssSlate, brand.midnightSlate))
    } else {
        Brush.verticalGradient(listOf(scheme.background, scheme.surface, scheme.background))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .testTag("vector_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = size.height / 14f
            for (i in 1..12) {
                drawLine(
                    color = brand.gold.copy(alpha = if (brand.isHighContrast) 0.10f else 0.05f),
                    start = Offset(0f, step * i),
                    end = Offset(size.width, step * (i - 0.6f)),
                    strokeWidth = 1.4f
                )
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.scale(emblemScale)
            ) {
                VectorLetterALogo(size = 112.dp, animated = true)
            }

            Spacer(Modifier.height(16.dp))

            AnimatedVisibility(
                visible = step1,
                enter = fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 4 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = appTitle,
                        fontFamily = ArefRuqaaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        color = brand.onHeroContainer,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = clientName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = brand.warmAmber,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            AnimatedVisibility(
                visible = step2,
                enter = fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 4 }
            ) {
                CalligraphicBrandSeal(
                    title = officeName,
                    subtitle = clientName,
                    badgeTag = "الاستشاري والجهة المالكة"
                )
            }

            Spacer(Modifier.height(16.dp))

            AnimatedVisibility(
                visible = step3,
                enter = fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 4 }
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = brand.heroChipBg,
                    border = BorderStroke(if (brand.isHighContrast) 1.5.dp else 1.dp, brand.gold.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = BrandConstants.CREATED_BY_LABEL,
                            style = MaterialTheme.typography.labelMedium,
                            color = brand.warmAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = engineerCredit,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = phone,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            LinearProgressIndicator(
                progress = { splashProgress },
                color = brand.gold,
                trackColor = brand.heroChipBg,
                modifier = Modifier
                    .width(180.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Spacer(Modifier.height(10.dp))
            androidx.compose.material3.TextButton(
                onClick = { if (initReady) onFinished() },
                modifier = Modifier.testTag("splash_skip_button")
            ) {
                Text(
                    text = "دخول الآن",
                    color = brand.warmAmber,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
