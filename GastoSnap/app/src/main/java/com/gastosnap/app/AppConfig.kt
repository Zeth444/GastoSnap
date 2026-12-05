package com.gastosnap.app

object AppConfig {
    val apiBaseUrl: String = BuildConfig.API_BASE_URL.let { if (it.endsWith("/")) it else "$it/" }
    val carnetUltimos4: String = BuildConfig.CARNET.takeLast(4)
}
