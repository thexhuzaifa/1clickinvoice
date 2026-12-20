package com.invoice.oneclick.ads

/**
 * AdMob Configuration for 1Click Invoice Maker.
 * Contains Google AdMob official test IDs and helpers for release swapping.
 */
object AdConfig {
    const val USE_TEST_ADS = true

    // Official Google AdMob Test App ID & Unit IDs
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/9214589741"
    const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

    // Real IDs (to be filled before production release)
    private const val REAL_BANNER_ID = "ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX"
    private const val REAL_INTERSTITIAL_ID = "ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX"
    private const val REAL_REWARDED_ID = "ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX"

    val bannerAdUnitId: String
        get() = if (USE_TEST_ADS) TEST_BANNER_ID else REAL_BANNER_ID

    val interstitialAdUnitId: String
        get() = if (USE_TEST_ADS) TEST_INTERSTITIAL_ID else REAL_INTERSTITIAL_ID

    val rewardedAdUnitId: String
        get() = if (USE_TEST_ADS) TEST_REWARDED_ID else REAL_REWARDED_ID
}
