package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopNavy
import com.example.ui.theme.LoopNavyDeep
import com.example.ui.theme.LoopNavySurface
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopWhite
import kotlinx.coroutines.delay

private data class OnboardingSlide(
  val title: String,
  val subtitle: String,
  val imageRes: Int,
  val badge: String,
)

@Composable
fun AuthAndOnboardingScreen(onAuthSuccess: () -> Unit) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var showSplash by remember { mutableStateOf(true) }
  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = {},
      scope = scope,
    )
    delay(1100L)
    showSplash = false
  }

  val slides = remember {
    listOf(
      OnboardingSlide(
        title = "Create. Watch. Earn.",
        subtitle = "India Ka Apna Video World. Watch 10–60s HD reels, discover Indian creators & earn Loop Points.",
        imageRes = R.drawable.img_hero_banner,
        badge = "WELCOME TO LOOP INDIA",
      ),
      OnboardingSlide(
        title = "Creator Studio & Revenue",
        subtitle = "Record with CameraX, track live views & engagement analytics, and apply for creator monetization.",
        imageRes = R.drawable.img_creator_studio,
        badge = "FOR CREATORS",
      ),
      OnboardingSlide(
        title = "Real Rewards & Recharges",
        subtitle = "Daily check-ins, verified engagement tasks, mobile recharge redemption & Loop Gold Premium.",
        imageRes = R.drawable.img_rewards_banner,
        badge = "VIEWER REWARDS",
      ),
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(LoopNavyDeep, LoopNavy, LoopNavySurface)
        )
      )
      .statusBarsPadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    if (showSplash) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(32.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_loop_icon),
          contentDescription = stringResource(R.string.cd_loop_logo),
          modifier = Modifier
            .size(104.dp)
            .clip(RoundedCornerShape(28.dp)),
        )
        Spacer(Modifier.height(20.dp))
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.displayLarge,
          color = LoopWhite,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.tagline_primary),
          style = MaterialTheme.typography.titleLarge,
          color = LoopOrange,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = stringResource(R.string.tagline_secondary),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      AnimatedVisibility(
        visible = true,
        enter = fadeIn() + slideInVertically { it / 8 },
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 560.dp)
            .padding(horizontal = 20.dp, vertical = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // Brand Header
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_loop_icon),
              contentDescription = stringResource(R.string.cd_loop_logo),
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column {
              Text(
                text = "LOOP INDIA",
                style = MaterialTheme.typography.titleLarge,
                color = LoopWhite,
              )
              Text(
                text = "Create. Watch. Earn. • India Ka Apna Video World. 🇮🇳",
                style = MaterialTheme.typography.labelSmall,
                color = LoopOrange,
              )
            }
          }

          Spacer(Modifier.height(20.dp))

          // Onboarding Carousel
          val pagerState = rememberPagerState(pageCount = { slides.size })
          HorizontalPager(
            state = pagerState,
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          ) { page ->
            val slide = slides[page]
            Card(
              shape = RoundedCornerShape(24.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            ) {
              Column(modifier = Modifier.fillMaxSize()) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                ) {
                  Image(
                    painter = painterResource(id = slide.imageRes),
                    contentDescription = slide.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                  Surface(
                    color = LoopNavyDeep.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                      .align(Alignment.TopStart)
                      .padding(14.dp),
                  ) {
                    Text(
                      text = slide.badge,
                      style = MaterialTheme.typography.labelSmall,
                      color = LoopOrange,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                  }
                }
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                ) {
                  Text(
                    text = slide.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = LoopWhite,
                  )
                  Spacer(Modifier.height(8.dp))
                  Text(
                    text = slide.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(14.dp))

          // Pager dots
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            repeat(slides.size) { index ->
              val selected = pagerState.currentPage == index
              Box(
                modifier = Modifier
                  .height(8.dp)
                  .width(if (selected) 24.dp else 8.dp)
                  .clip(CircleShape)
                  .background(if (selected) LoopOrange else MaterialTheme.colorScheme.outline)
              )
            }
          }

          Spacer(Modifier.height(16.dp))

          // Highlights row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            FeaturePill(Icons.Rounded.PlayCircle, "HD Reels")
            FeaturePill(Icons.Rounded.CurrencyRupee, "Recharge & ₹")
            FeaturePill(Icons.Rounded.AutoAwesome, "Creator Studio")
          }

          Spacer(Modifier.height(18.dp))

          authError?.let { msg ->
            Surface(
              color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            ) {
              Text(
                text = msg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          // Primary Google Sign-In CTA
          Button(
            onClick = {
              authError = null
              isSigningIn = true
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                  isSigningIn = false
                  onAuthSuccess()
                },
                onAuthError = { msg ->
                  isSigningIn = false
                  authError = msg
                },
                scope = scope,
                onAuthCancelled = {
                  isSigningIn = false
                },
              )
            },
            enabled = !isSigningIn,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = LoopOrange,
              contentColor = LoopWhite,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("google_sign_in_button"),
          ) {
            if (isSigningIn) {
              CircularProgressIndicator(
                color = LoopWhite,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(24.dp),
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(10.dp))
              Text(
                text = stringResource(R.string.sign_in_google),
                style = MaterialTheme.typography.titleMedium,
              )
            }
          }

          Spacer(Modifier.height(10.dp))
          Text(
            text = "Secured by Google Sign-In • Viewer & Creator accounts supported",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }
}

@Composable
private fun FeaturePill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    shape = RoundedCornerShape(50),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = LoopGold,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = LoopWhite,
      )
    }
  }
}
