package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldBright
import com.example.ui.theme.LuxuryGoldDeep
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalPurple
import kotlinx.coroutines.delay

@Composable
fun LuxurySplashScreen(onFinished: () -> Unit) {
    val scale = remember { Animatable(0.72f) }
    val alpha = remember { Animatable(0f) }

    val pulse = rememberInfiniteTransition(label = "splash_glow")
    val glowScale by pulse.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(500))
        scale.animateTo(1f, animationSpec = spring(dampingRatio = 0.6f, stiffness = 220f))
        delay(900)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF28104B), ObsidianBg, Color.Black),
                    radius = 900f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(32.dp)
                .alpha(alpha.value)
        ) {
            Box(
                modifier = Modifier
                    .size(196.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    RoyalPurple.copy(alpha = 0.52f),
                                    LuxuryGold.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                radius = size.maxDimension * 0.78f * glowScale
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_brand_crown),
                    contentDescription = "Premium Music Player Crown Icon",
                    modifier = Modifier
                        .size(164.dp)
                        .scale(scale.value)
                        .clip(RoundedCornerShape(36.dp))
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                listOf(LuxuryGoldBright, LuxuryGold, LuxuryGoldDeep)
                            ),
                            shape = RoundedCornerShape(36.dp)
                        )
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "PREMIUM",
                style = MaterialTheme.typography.displayLarge.copy(
                    brush = Brush.linearGradient(
                        listOf(LuxuryGoldBright, LuxuryGold, LuxuryGoldDeep)
                    )
                ),
                textAlign = TextAlign.Center
            )
            Text(
                text = "MUSIC PLAYER",
                style = MaterialTheme.typography.headlineLarge,
                color = ChampagneWhite,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "ROYAL AUDIO  •  HD CINEMA",
                style = MaterialTheme.typography.labelMedium,
                color = ChampagneWhite.copy(alpha = 0.65f)
            )
            Spacer(modifier = Modifier.height(34.dp))
            LinearProgressIndicator(
                color = LuxuryGold,
                trackColor = RoyalPurple.copy(alpha = 0.25f),
                modifier = Modifier
                    .size(width = 148.dp, height = 3.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}
