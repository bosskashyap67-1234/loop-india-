package com.example.data

enum class LoopLanguage(
  val code: String,
  val displayName: String,
  val nativeLabel: String,
) {
  ENGLISH("en", "English", "English"),
  HINDI("hi", "Hindi", "हिन्दी"),
  HINGLISH("hinglish", "Hinglish", "Hinglish"),
}

data class LocalizedLabels(
  val navHome: String,
  val navExplore: String,
  val navUpload: String,
  val navRewards: String,
  val navProfile: String,
  val taglinePrimary: String,
  val taglineSecondary: String,
  val exploreHeading: String,
  val rewardsHeading: String,
  val uploadHeading: String,
  val chatTitle: String,
  val liveTitle: String,
  val helpTitle: String,
)

object LoopStrings {
  // Architecture registry for extensible Indian regional language packs
  val supportedRegionalPackArchitecture = listOf(
    "English (en)",
    "Hindi (hi)",
    "Hinglish (hinglish)",
    "Tamil (ta - pack ready)",
    "Telugu (te - pack ready)",
    "Marathi (mr - pack ready)",
    "Bengali (bn - pack ready)",
    "Gujarati (gu - pack ready)",
    "Kannada (kn - pack ready)",
    "Punjabi (pa - pack ready)",
  )

  fun labelsFor(code: String): LocalizedLabels = when (code) {
    "hi" -> LocalizedLabels(
      navHome = "होम",
      navExplore = "खोजें",
      navUpload = "अपलोड",
      navRewards = "इनाम",
      navProfile = "प्रोफ़ाइल",
      taglinePrimary = "बनाएँ। देखें। कमाएँ।",
      taglineSecondary = "इंडिया का अपना वीडियो वर्ल्ड। \uD83C\uDDEE\uD83C\uDDF3",
      exploreHeading = "भारत एक्सप्लोर करें",
      rewardsHeading = "रिवॉर्ड और लूप गोल्ड",
      uploadHeading = "रील बनाएँ और अपलोड करें",
      chatTitle = "चैट और संदेश",
      liveTitle = "लाइव स्ट्रीम",
      helpTitle = "सहायता केंद्र",
    )
    "hinglish" -> LocalizedLabels(
      navHome = "Home",
      navExplore = "Explore",
      navUpload = "Upload",
      navRewards = "Rewards",
      navProfile = "Profile",
      taglinePrimary = "Banao. Dekho. Kamao.",
      taglineSecondary = "India Ka Apna Video World. \uD83C\uDDEE\uD83C\uDDF3",
      exploreHeading = "Explore Karein Bharat",
      rewardsHeading = "Rewards & Loop Gold",
      uploadHeading = "Reel Banao & Upload Karo",
      chatTitle = "Direct Chat & DMs",
      liveTitle = "Live Streams",
      helpTitle = "Help & Support",
    )
    else -> LocalizedLabels(
      navHome = "Home",
      navExplore = "Explore",
      navUpload = "Upload",
      navRewards = "Rewards",
      navProfile = "Profile",
      taglinePrimary = "Create. Watch. Earn.",
      taglineSecondary = "India Ka Apna Video World. \uD83C\uDDEE\uD83C\uDDF3",
      exploreHeading = "Explore Bharat",
      rewardsHeading = "Rewards & Loop Gold",
      uploadHeading = "Create & Upload",
      chatTitle = "Direct Chat",
      liveTitle = "Live Streams",
      helpTitle = "Help Center",
    )
  }
}
