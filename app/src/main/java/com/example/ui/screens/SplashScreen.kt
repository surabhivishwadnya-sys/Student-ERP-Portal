package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.SdmBackground

@Composable
fun SplashScreen(
    modifier: Modifier = Modifier
) {
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Fade in logo
        alpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000)
        )
        // Fade out before transition (at 2.2s to look ultra-smooth)
        alpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 800, delayMillis = 1200)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SdmBackground)
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_sdmcet_logo),
            contentDescription = "SDMCET College Logo",
            modifier = Modifier
                .size(150.dp)
                .alpha(alpha.value)
                .testTag("college_logo_splash"),
            contentScale = ContentScale.Fit
        )
    }
}
