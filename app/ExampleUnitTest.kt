package com.example

import com.example.data.AdMobPolicyController
import com.example.data.DefaultRechargeGateway
import com.example.data.FeedRecommendationEngine
import com.example.data.SubscriptionBillingGateway
import com.example.model.LoopCatalog
import com.example.model.ShortVideo
import com.example.model.UserProfile
import com.example.model.WatchHistoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun subscriptionPlansAndRechargeCatalog_matchSpecification() {
    assertEquals(listOf(49L, 129L, 399L), LoopCatalog.subscriptionPlans.map { it.amountInr })
    assertEquals(listOf("Jio", "Airtel", "Vi", "BSNL"), LoopCatalog.rechargeOperators)
    assertTrue(LoopCatalog.rechargePlans.all { it.pointsCost == it.amountInr * 10L })
  }

  @Test
  fun recommendationEngine_prioritizesInterestsAndFiltersBlocked() {
    val profile = UserProfile(userId = "u1", interests = listOf("Tech"))
    val videos = listOf(
      ShortVideo(id = "v_comedy", creatorId = "c1", category = "Comedy", viewsCount = 100L),
      ShortVideo(id = "v_tech", creatorId = "c2", category = "Tech", viewsCount = 100L),
      ShortVideo(id = "v_blocked", creatorId = "c_bad", category = "Tech", viewsCount = 50000L),
    )
    val ranked = FeedRecommendationEngine.rankForYouFeed(
      videos = videos,
      profile = profile,
      followingIds = emptySet(),
      watchHistory = listOf(WatchHistoryItem(videoId = "v_comedy", category = "Comedy")),
      blockedUserIds = setOf("c_bad"),
    )
    assertEquals(listOf("v_tech", "v_comedy"), ranked.map { it.id })
  }

  @Test
  fun admobPolicyController_respectsPremiumAndFrequencyInterval() {
    assertFalse(AdMobPolicyController.shouldShowFeedNativeSlot(index = 0, isPremiumUser = false))
    assertFalse(AdMobPolicyController.shouldShowFeedNativeSlot(index = 3, isPremiumUser = false))
    assertTrue(AdMobPolicyController.shouldShowFeedNativeSlot(index = 6, isPremiumUser = false))
    assertFalse(AdMobPolicyController.shouldShowFeedNativeSlot(index = 6, isPremiumUser = true))
  }

  @Test
  fun gatewayReferenceBuilders_formatValidIds() {
    val rechargeRef = DefaultRechargeGateway.buildPendingReference("Jio")
    val orderRef = SubscriptionBillingGateway.buildOrderReference("monthly_49")
    assertTrue(rechargeRef.startsWith("LOOP_JIO_"))
    assertTrue(orderRef.startsWith("GPB_MONTHLY_49_"))
  }
}
