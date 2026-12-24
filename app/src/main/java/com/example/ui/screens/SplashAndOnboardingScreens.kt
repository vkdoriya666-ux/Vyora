package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.CosmicBackground
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.VipGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    var visible by remember { mutableStateOf(false) }

    val pulse = if (reducedMotion) {
        1f
    } else {
        val anim by rememberInfiniteTransition(label = "splash_pulse").animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scale"
        )
        anim
    }

    val entranceAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 650),
        label = "splash_alpha"
    )
    val entranceScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.92f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 650, easing = FastOutSlowInEasing),
        label = "splash_scale"
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(if (reducedMotion) 900 else 1700)
        onFinished()
    }

    CosmicBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(32.dp)
                .alpha(entranceAlpha)
                .scale(entranceScale),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .scale(pulse)
                    .clip(RoundedCornerShape(34.dp))
                    .border(
                        width = 1.8.dp,
                        brush = Brush.linearGradient(listOf(ElectricViolet, ElectricBlue, CyanHighlight)),
                        shape = RoundedCornerShape(34.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vyora_icon_v2),
                    contentDescription = "VYORA emblem",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "VYORA",
                style = MaterialTheme.typography.displayLarge.copy(
                    letterSpacing = 9.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "SOCIAL UNIVERSE • VIRTUAL LIFE • AI WORLDS",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.8.sp),
                color = CyanHighlight
            )
            Spacer(modifier = Modifier.height(32.dp))
            Box(
                modifier = Modifier
                    .width(132.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(listOf(ElectricViolet, ElectricBlue, CyanHighlight))
                    )
                    .alpha(0.85f)
            )
        }
    }
}

private data class OnboardingPage(
    val badge: String,
    val title: String,
    val body: String,
    val icon: ImageVector,
    val accent: Color,
    val imageRes: Int
)

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val pages = listOf(
        OnboardingPage(
            badge = "SOCIAL UNIVERSE",
            title = "Enter a Living Social Universe",
            body = "Connect with explorers, join live orbital hubs, and chat in real time inside a persistent midnight-cosmos network.",
            icon = Icons.Rounded.Explore,
            accent = CyanHighlight,
            imageRes = R.drawable.img_vyora_onboarding_nexus
        ),
        OnboardingPage(
            badge = "VIRTUAL LIFE",
            title = "Craft Your Identity & Home",
            body = "Customize futuristic avatars, collect digital fashion, and build your personal virtual sanctuary across VYORA.",
            icon = Icons.Rounded.Home,
            accent = ElectricViolet,
            imageRes = R.drawable.img_vyora_universe_hero
        ),
        OnboardingPage(
            badge = "AI WORLD CREATION",
            title = "Forge Worlds & Companions",
            body = "Create new worlds, stories, AI companions, and mini-game blueprints in seconds.",
            icon = Icons.Rounded.AutoAwesome,
            accent = ElectricBlue,
            imageRes = R.drawable.img_vyora_world_cyber
        ),
        OnboardingPage(
            badge = "MULTIPLAYER MISSIONS",
            title = "Squad Up & Solve Mysteries",
            body = "Deploy co-op missions, uncover orbital mystery cases, earn real XP, and climb the live community leaderboard.",
            icon = Icons.Rounded.Flag,
            accent = VipGold,
            imageRes = R.drawable.img_vyora_mystery_portal
        )
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightVoid)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { index ->
            val page = pages[index]
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = page.imageRes),
                    contentDescription = page.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MidnightVoid.copy(alpha = 0.55f),
                                    MidnightVoid.copy(alpha = 0.30f),
                                    MidnightVoid.copy(alpha = 0.88f),
                                    MidnightVoid
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(page.accent.copy(alpha = 0.18f))
                                .border(1.dp, page.accent.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = page.icon,
                                contentDescription = null,
                                tint = page.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        VyoraBadge(label = page.badge, color = page.accent)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = page.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(116.dp))
                }
            }
        }

        // Top bar Skip action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "VYORA",
                style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 3.sp),
                color = MaterialTheme.colorScheme.onBackground
            )
            TextButton(
                onClick = onComplete,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text(text = "Skip", color = CyanHighlight)
            }
        }

        // Bottom controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pages.size) { i ->
                    val active = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 28.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (active) CyanHighlight else Color.White.copy(alpha = 0.3f))
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            val isLast = pagerState.currentPage == pages.lastIndex
            VyoraPrimaryButton(
                text = if (isLast) "Enter VYORA" else "Continue",
                onClick = {
                    if (isLast) {
                        onComplete()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                modifier = Modifier.testTag("onboarding_continue_button")
            )
        }
    }
}
