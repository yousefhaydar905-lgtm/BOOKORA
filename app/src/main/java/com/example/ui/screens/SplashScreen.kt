package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.BookoraLogoMark
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.DeepRoyalNavy
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MidnightNavy
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    isReady: Boolean,
    onSplashFinished: () -> Unit
) {
    val scale = remember { Animatable(0.82f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        scale.animateTo(1f, animationSpec = tween(650, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(isReady) {
        if (isReady) {
            delay(1150)
            onSplashFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightNavy, DeepRoyalNavy, MidnightNavy)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Soft radial gold aura
        Box(
            modifier = Modifier
                .size(280.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(AntiqueGold.copy(alpha = 0.20f), Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier
                .padding(32.dp)
                .scale(scale.value)
                .alpha(alpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BookoraLogoMark(size = 96.dp)
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "BOOKORA",
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 42.sp,
                letterSpacing = 5.sp,
                color = IvoryText
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(1.5.dp)
                    .background(AntiqueGold)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "YOUR DIGITAL LIBRARY",
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 2.6.sp,
                color = ChampagneGold
            )
            Spacer(modifier = Modifier.height(44.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp,
                color = AntiqueGold
            )
        }
    }
}
