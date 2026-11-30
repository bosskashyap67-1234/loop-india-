package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AdMobPolicyController
import com.example.data.FeedRecommendationEngine
import com.example.model.LoopCatalog
import com.example.model.ShortVideo
import com.example.model.UserProfile
import com.example.model.WatchHistoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `brand identity strings and catalog plans match LOOP INDIA specs`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("LOOP INDIA", context.getString(R.string.app_name))
    assertEquals("Create. Watch. Earn.", context.getString(R.string.tagline_primary))
    assertEquals(listOf(49L, 129L, 399L), LoopCatalog.subscriptionPlans.map { it.amountInr })
    assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
  }

  @Test
  fun `recommendation engine prioritizes interests and suppresses blocked creators`() {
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
  fun `admob policy hides feed native ads for Loop Gold subscribers`() {
    assertFalse(AdMobPolicyController.shouldShowFeedNativeSlot(index = 6, isPremiumUser = true))
    assertTrue(AdMobPolicyController.shouldShowFeedNativeSlot(index = 6, isPremiumUser = false))
    assertFalse(AdMobPolicyController.shouldShowFeedNativeSlot(index = 0, isPremiumUser = false))
  }
}
