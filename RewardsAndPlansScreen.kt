package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.LocalActivity
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdMobPolicyController
import com.example.model.LoopCatalog
import com.example.model.PaymentRecord
import com.example.model.RechargePlan
import com.example.model.RechargeRequest
import com.example.model.SubscriptionPlan
import com.example.model.SubscriptionRecord
import com.example.model.UiState
import com.example.model.UserPrivateInfo
import com.example.model.UserProfile
import com.example.model.WalletSummary
import com.example.model.WalletTransaction
import com.example.ui.theme.LoopCrimson
import com.example.ui.theme.LoopEmerald
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopNavy
import com.example.ui.theme.LoopNavyDeep
import com.example.ui.theme.LoopNavyElevated
import com.example.ui.theme.LoopNavySurface
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class RewardsTab(val label: String) {
  REWARDS_RECHARGE("Rewards & Recharge"),
  LOOP_GOLD("Loop Gold Plans"),
}

@Composable
fun RewardsAndPlansScreen(
  userProfile: UserProfile?,
  privateInfo: UserPrivateInfo?,
  walletState: UiState<WalletSummary?>,
  transactionsState: UiState<List<WalletTransaction>>,
  rechargeRequestsState: UiState<List<RechargeRequest>>,
  subscriptionsState: UiState<List<SubscriptionRecord>>,
  paymentsState: UiState<List<PaymentRecord>>,
  isBusy: Boolean,
  initialShowPremium: Boolean = false,
  onClaimDailyCheckIn: () -> Unit,
  onClaimRewardedAd: () -> Unit,
  onSubmitRecharge: (String, String, RechargePlan) -> Unit,
  onActivateSubscription: (SubscriptionPlan) -> Unit,
  onCancelSubscription: (String) -> Unit,
) {
  val context = LocalContext.current
  var activeTab by remember(initialShowPremium) {
    mutableStateOf(if (initialShowPremium) RewardsTab.LOOP_GOLD else RewardsTab.REWARDS_RECHARGE)
  }

  val wallet = (walletState as? UiState.Success)?.data
  val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
  val checkedInToday = wallet?.lastCheckInDate == todayStr

  var mobileInput by remember(privateInfo?.mobileNumber) {
    mutableStateOf(privateInfo?.mobileNumber.orEmpty())
  }
  var selectedOperator by remember { mutableStateOf("Jio") }
  var selectedPlan by remember { mutableStateOf(LoopCatalog.rechargePlans[1]) }
  var showRewardedAdConfirm by remember { mutableStateOf(false) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(LoopNavy)
      .statusBarsPadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp),
    ) {
      item {
        Text(
          text = "Rewards & Loop Gold",
          style = MaterialTheme.typography.headlineLarge,
          color = LoopWhite,
        )
        Text(
          text = "Earn Loop Points legitimately • Redeem mobile recharge or go ad-free",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          RewardsTab.entries.forEach { tab ->
            val selected = activeTab == tab
            Surface(
              color = if (selected) LoopOrange else LoopNavySurface,
              shape = RoundedCornerShape(50),
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { activeTab = tab }
                .testTag("rewards_tab_${tab.name.lowercase()}"),
            ) {
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelLarge,
                color = LoopWhite,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
              )
            }
          }
        }
      }

      if (activeTab == RewardsTab.REWARDS_RECHARGE) {
        // Wallet Hero Card
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(128.dp),
              ) {
                Image(
                  painter = painterResource(id = R.drawable.img_rewards_banner),
                  contentDescription = stringResource(R.string.cd_rewards_banner),
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .background(LoopNavyDeep.copy(alpha = 0.52f)),
                )
                Column(
                  modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
                ) {
                  Text(
                    text = "LOOP POINTS WALLET",
                    style = MaterialTheme.typography.labelSmall,
                    color = LoopGold,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${wallet?.pointsBalance ?: 0L} pts",
                    style = MaterialTheme.typography.displayLarge,
                    color = LoopWhite,
                  )
                  Text(
                    text = "10 Points = ₹1 Recharge Value • Streak: ${wallet?.checkInStreak ?: 0L} days",
                    style = MaterialTheme.typography.labelSmall,
                    color = LoopWhite.copy(alpha = 0.85f),
                  )
                }
              }

              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
              ) {
                Button(
                  onClick = onClaimDailyCheckIn,
                  enabled = !isBusy && !checkedInToday,
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (checkedInToday) LoopNavyElevated else LoopOrange
                  ),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("daily_checkin_button"),
                ) {
                  Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(if (checkedInToday) "Checked In" else "Check-In (+25)")
                }

                OutlinedButton(
                  onClick = { showRewardedAdConfirm = true },
                  enabled = !isBusy && (wallet?.sharesToday ?: 0L) < AdMobPolicyController.MAX_REWARDED_ADS_PER_DAY,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("opt_in_rewarded_ad_button"),
                ) {
                  Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = LoopGold, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Opt-In Ad (+20)", color = LoopWhite)
                }
              }
            }
          }
        }

        // Daily Tasks & Anti-Fraud Transparency
        item {
          val watched = if (wallet?.dailyActionDate == todayStr) wallet.videosWatchedToday else 0L
          val liked = if (wallet?.dailyActionDate == todayStr) wallet.likesGivenToday else 0L
          val ads = if (wallet?.dailyActionDate == todayStr) wallet.sharesToday else 0L

          Card(
            colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.padding(16.dp),
            ) {
              Text(
                text = "Daily Verified Tasks",
                style = MaterialTheme.typography.titleLarge,
                color = LoopWhite,
              )
              TaskProgressRow("Watch reels (10s+ real watch)", watched, 20L, "+5 pts/reel")
              TaskProgressRow("Engage & like community reels", liked, 10L, "+2 pts/like")
              TaskProgressRow("Voluntary opt-in Rewarded Ads", ads, 5L, "+20 pts/ad")
              Text(
                text = "Anti-fraud policy: Automated views, bots, or ad clicks are never rewarded.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Referral Card
        item {
          val refCode = userProfile?.referralCode ?: "LOOPINDIA"
          Card(
            colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.padding(16.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Invite Friends & Earn",
                  style = MaterialTheme.typography.titleMedium,
                  color = LoopWhite,
                )
                Text(
                  text = "Code: $refCode",
                  style = MaterialTheme.typography.labelMedium,
                  color = LoopOrange,
                )
              }
              IconButton(
                onClick = {
                  val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                  cb.setPrimaryClip(ClipData.newPlainText("Referral Code", refCode))
                },
              ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy referral code", tint = LoopWhite)
              }
              IconButton(
                onClick = {
                  val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                      Intent.EXTRA_TEXT,
                      "Join LOOP INDIA (Create. Watch. Earn.) with my referral code $refCode!"
                    )
                  }
                  context.startActivity(Intent.createChooser(intent, "Share Referral Code"))
                },
              ) {
                Icon(Icons.Rounded.Share, contentDescription = "Share referral code", tint = LoopOrange)
              }
            }
          }
        }

        // Mobile Recharge Redemption
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              verticalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.padding(16.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = LoopOrange)
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "Mobile Recharge Redemption",
                  style = MaterialTheme.typography.titleLarge,
                  color = LoopWhite,
                )
              }

              OutlinedTextField(
                value = mobileInput,
                onValueChange = { input ->
                  val digits = input.filter { it.isDigit() }.take(10)
                  mobileInput = digits
                },
                label = { Text("10-Digit Mobile Number") },
                prefix = { Text("+91 ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("recharge_mobile_input"),
              )

              Text("Select Operator", style = MaterialTheme.typography.labelLarge, color = LoopWhite)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LoopCatalog.rechargeOperators.forEach { op ->
                  val active = selectedOperator == op
                  Surface(
                    color = if (active) LoopOrange else LoopNavyElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                      .weight(1f)
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { selectedOperator = op },
                  ) {
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier.padding(vertical = 10.dp),
                    ) {
                      Text(op, style = MaterialTheme.typography.labelLarge, color = LoopWhite)
                    }
                  }
                }
              }

              Text("Select Recharge Plan", style = MaterialTheme.typography.labelLarge, color = LoopWhite)
              LoopCatalog.rechargePlans.forEach { plan ->
                val active = selectedPlan.amountInr == plan.amountInr
                Surface(
                  color = if (active) LoopOrange.copy(alpha = 0.2f) else LoopNavyElevated,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { selectedPlan = plan },
                ) {
                  Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp),
                  ) {
                    Column {
                      Text(plan.label, style = MaterialTheme.typography.titleMedium, color = LoopWhite)
                      Text(plan.validity, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                      text = "${plan.pointsCost} pts",
                      style = MaterialTheme.typography.labelMedium,
                      color = LoopGold,
                    )
                  }
                }
              }

              Button(
                onClick = { onSubmitRecharge(mobileInput, selectedOperator, selectedPlan) },
                enabled = !isBusy && Regex("^[6-9][0-9]{9}$").matches(mobileInput),
                colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(52.dp)
                  .testTag("submit_recharge_button"),
              ) {
                if (isBusy) {
                  CircularProgressIndicator(color = LoopWhite, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                  Text("Redeem ${selectedPlan.pointsCost} pts for ₹${selectedPlan.amountInr}")
                }
              }
              Text(
                text = "Status remains Pending Verification until confirmed by the licensed recharge provider webhook. Failed recharges automatically refund points.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Recharge Requests History
        val recharges = (rechargeRequestsState as? UiState.Success)?.data.orEmpty()
        if (recharges.isNotEmpty()) {
          item {
            Text(
              text = "Recharge History",
              style = MaterialTheme.typography.titleLarge,
              color = LoopWhite,
            )
          }
          items(recharges, key = { it.id }) { req ->
            Card(
              colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp),
              ) {
                Column {
                  Text(
                    text = "${req.operator} ₹${req.amountInr} • +91 ${req.mobileNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    color = LoopWhite,
                  )
                  Text(
                    text = "TXN: ${req.providerTxnId} • -${req.pointsDeducted} pts",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                val statusColor =
                  when (req.status) {
                    "success" -> LoopEmerald
                    "failed_refunded" -> LoopCrimson
                    else -> LoopGold
                  }
                Surface(
                  color = statusColor.copy(alpha = 0.18f),
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = req.status.replace("_", " ").uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }
        }

        // Wallet Transaction Ledger
        val txs = (transactionsState as? UiState.Success)?.data.orEmpty()
        item {
          Text(
            text = "Points Ledger (${txs.size})",
            style = MaterialTheme.typography.titleLarge,
            color = LoopWhite,
          )
        }
        if (txs.isEmpty()) {
          item {
            Text(
              text = "Claim your Daily Check-In or watch reels to start earning Loop Points.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          items(txs, key = { it.id }) { tx ->
            Surface(
              color = LoopNavySurface,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(tx.title, style = MaterialTheme.typography.bodyMedium, color = LoopWhite)
                  Text(
                    tx.type.replace("_", " ").uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = if (tx.pointsDelta >= 0) "+${tx.pointsDelta} pts" else "${tx.pointsDelta} pts",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (tx.pointsDelta >= 0) LoopEmerald else LoopCrimson,
                )
              }
            }
          }
        }
      } else {
        // LOOP GOLD PREMIUM PLANS
        val subs = (subscriptionsState as? UiState.Success)?.data.orEmpty()
        val activeSub = subs.firstOrNull { it.status == "active" }
        val payments = (paymentsState as? UiState.Success)?.data.orEmpty()

        if (activeSub != null) {
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(16.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = LoopGold)
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = "Active Plan: ${activeSub.planName}",
                    style = MaterialTheme.typography.titleLarge,
                    color = LoopGold,
                  )
                }
                Text(
                  text = "Ref: ${activeSub.paymentRef} • Auto-renew: ${if (activeSub.autoRenew) "ON" else "OFF"}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = LoopWhite,
                )
                OutlinedButton(
                  onClick = { onCancelSubscription(activeSub.id) },
                  enabled = !isBusy,
                  modifier = Modifier.testTag("cancel_subscription_button"),
                ) {
                  Text("Cancel Auto-Renewal", color = LoopCrimson)
                }
              }
            }
          }
        }

        items(LoopCatalog.subscriptionPlans, key = { it.planId }) { plan ->
          Card(
            colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.padding(16.dp),
            ) {
              Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column {
                  Text(plan.title, style = MaterialTheme.typography.titleLarge, color = LoopWhite)
                  Text(plan.durationLabel, style = MaterialTheme.typography.labelSmall, color = LoopOrange)
                }
                Surface(
                  color = LoopGold.copy(alpha = 0.2f),
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = plan.savingsLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = LoopGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CurrencyRupee, contentDescription = null, tint = LoopOrange)
                Text(
                  text = "${plan.amountInr}",
                  style = MaterialTheme.typography.headlineLarge,
                  color = LoopWhite,
                )
              }

              plan.perks.forEach { perk ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = LoopEmerald,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(perk, style = MaterialTheme.typography.bodyMedium, color = LoopWhite)
                }
              }

              Button(
                onClick = { onActivateSubscription(plan) },
                enabled = !isBusy && activeSub?.planId != plan.planId,
                colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("subscribe_${plan.planId}"),
              ) {
                Text(
                  if (activeSub?.planId == plan.planId) "Current Plan"
                  else "Subscribe ₹${plan.amountInr}"
                )
              }
            }
          }
        }

        if (payments.isNotEmpty()) {
          item {
            Text(
              text = "Payment & Billing History",
              style = MaterialTheme.typography.titleLarge,
              color = LoopWhite,
            )
          }
          items(payments, key = { it.id }) { pay ->
            Surface(
              color = LoopNavySurface,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(12.dp),
              ) {
                Column {
                  Text(
                    text = "${pay.purpose.replace("_", " ").uppercase()} • ₹${pay.amountInr}",
                    style = MaterialTheme.typography.titleMedium,
                    color = LoopWhite,
                  )
                  Text(
                    text = "${pay.gateway} • ${pay.gatewayOrderId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = pay.status.replace("_", " ").uppercase(),
                  style = MaterialTheme.typography.labelSmall,
                  color = LoopGold,
                )
              }
            }
          }
        }
      }
    }
  }

  if (showRewardedAdConfirm) {
    AlertDialog(
      onDismissRequest = { showRewardedAdConfirm = false },
      title = { Text("Voluntary Rewarded Video") },
      text = {
        Text(
          "Watch an opt-in sponsored clip to earn +${AdMobPolicyController.REWARDED_AD_POINTS} Loop Points. " +
            "AdMob policies prohibit accidental or forced clicks; participation is strictly voluntary (max ${AdMobPolicyController.MAX_REWARDED_ADS_PER_DAY}/day)."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showRewardedAdConfirm = false
            onClaimRewardedAd()
          },
          colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
        ) {
          Text("Opt-In & Earn +20 pts")
        }
      },
      dismissButton = {
        TextButton(onClick = { showRewardedAdConfirm = false }) { Text("No Thanks") }
      },
    )
  }
}

@Composable
private fun TaskProgressRow(
  title: String,
  current: Long,
  max: Long,
  rewardLabel: String,
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(title, style = MaterialTheme.typography.bodyMedium, color = LoopWhite)
      Text("$current / $max • $rewardLabel", style = MaterialTheme.typography.labelSmall, color = LoopGold)
    }
    LinearProgressIndicator(
      progress = { (current.toFloat() / max.toFloat()).coerceIn(0f, 1f) },
      color = LoopOrange,
      trackColor = LoopNavyElevated,
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(RoundedCornerShape(50)),
    )
  }
}
