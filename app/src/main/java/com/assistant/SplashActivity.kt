package com.assistant

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay

/**
 * SplashActivity for Vesper
 *
 * Animation Timeline:
 * - 0-1600ms: Logo drawing animation (trimPath)
 * - 1800ms: "vesper" text fades in (600ms)
 * - 2200ms: "developed by shwifty" subtitle fades in (600ms)
 * - 3500ms: Navigate to MainActivity
 */
@SuppressLint("CustomSplashScreen")
class SplashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Enable edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            SplashScreen()
        }
    }

    @Composable
    private fun SplashScreen() {
        // Animation states
        var logoAnimationComplete by remember { mutableStateOf(false) }
        var showTitle by remember { mutableStateOf(false) }
        var showSubtitle by remember { mutableStateOf(false) }

        // Title alpha animation
        val titleAlpha by animateFloatAsState(
            targetValue = if (showTitle) 1f else 0f,
            animationSpec = tween(
                durationMillis = 600,
                easing = FastOutSlowInEasing
            ),
            label = "titleAlpha"
        )

        // Subtitle alpha animation
        val subtitleAlpha by animateFloatAsState(
            targetValue = if (showSubtitle) 1f else 0f,
            animationSpec = tween(
                durationMillis = 600,
                easing = FastOutSlowInEasing
            ),
            label = "subtitleAlpha"
        )

        // Animation sequence controller
        LaunchedEffect(Unit) {
            // Logo draws itself (handled by AnimatedVectorDrawable)
            delay(1600) // Wait for logo animation
            logoAnimationComplete = true

            delay(200) // Small pause after logo
            showTitle = true

            delay(400) // Pause between title and subtitle
            showSubtitle = true

            delay(900) // Show complete screen before transition

            // Navigate to MainActivity with fade transition
            navigateToMain()
        }

        // Splash Screen UI
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1a2131)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Animated Star Logo
                Image(
                    painter = painterResource(id = R.drawable.vesper_star_logo_animated),
                    contentDescription = "Vesper Logo",
                    modifier = Modifier.size(120.dp)
                )

                Spacer(modifier = Modifier.height(32.dp))

                // "vesper" title text
                Text(
                    text = "vesper",
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Normal,
                    fontStyle = FontStyle.Italic,
                    color = Color(0xFFccc0e1),
                    modifier = Modifier.alpha(titleAlpha)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // "developed by shwifty" subtitle
                Text(
                    text = "developed by shwifty",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Light,
                    color = Color(0xFF8a8a9e),
                    modifier = Modifier.alpha(subtitleAlpha)
                )
            }
        }
    }

    /**
     * Navigate to MainActivity with fade transition
     */
    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)

        // Fade transition effect
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)

        // Finish splash activity
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        // Clean up any resources if needed
    }
}
