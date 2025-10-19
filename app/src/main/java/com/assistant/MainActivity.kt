package com.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.Image
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import com.assistant.presentation.navigation.NavGraph
import com.assistant.presentation.settings.SettingsViewModel
import com.assistant.presentation.theme.AIAssistantTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: SettingsViewModel by viewModels()
    private var keepSplashScreenOn = true

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Keep splash screen visible while initializing
        splashScreen.setKeepOnScreenCondition { keepSplashScreenOn }

        enableEdgeToEdge()

        setContent {
            SplashContent(
                onSplashFinished = { keepSplashScreenOn = false }
            )
        }
    }

    @Composable
    private fun SplashContent(
        onSplashFinished: () -> Unit
    ) {
        var showApp by remember { mutableStateOf(false) }

        // Custom splash animation
        if (!showApp) {
            SplashAnimation(
                onComplete = {
                    showApp = true
                    onSplashFinished()
                }
            )
        } else {
            // Main app content
            val uiState by viewModel.state.collectAsStateWithLifecycle()
            val onboardingCompleted by viewModel.getOnboardingCompleted().collectAsStateWithLifecycle(initialValue = false)

            AIAssistantTheme {
                androidx.compose.material3.Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.background
                ) {
                    // Start at Chat if onboarding is complete, otherwise show Onboarding
                    NavGraph(
                        startDestination = if (onboardingCompleted) {
                            com.assistant.presentation.navigation.NavRoute.Chat.path
                        } else {
                            com.assistant.presentation.navigation.NavRoute.Onboarding.path
                        }
                    )
                }
            }
        }
    }

    @OptIn(ExperimentalAnimationGraphicsApi::class)
    @Composable
    private fun SplashAnimation(onComplete: () -> Unit) {
        // Animation states
        var showTitle by remember { mutableStateOf(false) }
        var showSubtitle by remember { mutableStateOf(false) }
        var playLogoAnimation by remember { mutableStateOf(false) }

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
            // Start logo animation immediately
            playLogoAnimation = true

            delay(1600) // Wait for logo animation to finish

            delay(200) // Small pause after logo
            showTitle = true

            delay(400) // Pause between title and subtitle
            showSubtitle = true

            delay(900) // Show complete screen before transition

            // Navigate to main app
            onComplete()
        }

        // Splash Screen UI
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1C2230)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Animated Star Logo
                val animatedVector = AnimatedImageVector.animatedVectorResource(R.drawable.vesper_star_logo_animated)
                Image(
                    painter = rememberAnimatedVectorPainter(
                        animatedImageVector = animatedVector,
                        atEnd = playLogoAnimation
                    ),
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
                    color = Color(0xFFC6BEDF),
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
}
