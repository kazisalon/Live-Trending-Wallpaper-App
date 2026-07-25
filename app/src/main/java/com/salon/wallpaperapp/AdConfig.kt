package com.salon.wallpaperapp

/**
 * AdMob ad unit IDs. In debug builds we always serve Google's official test ad unit,
 * never the real one - loading/clicking real ads from a dev device counts as invalid
 * traffic under AdMob policy and can get the whole account suspended.
 */
object AdConfig {
    private const val REAL_BANNER_AD_UNIT_ID = "ca-app-pub-3807921859878182/7060293988"
    private const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"

    private const val REAL_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3807921859878182/1616395615"
    private const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

    val bannerAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_BANNER_AD_UNIT_ID else REAL_BANNER_AD_UNIT_ID

    val interstitialAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_INTERSTITIAL_AD_UNIT_ID else REAL_INTERSTITIAL_AD_UNIT_ID
}
