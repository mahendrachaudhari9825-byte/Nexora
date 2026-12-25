package com.example

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Hilt root application. Firebase App Check is intentionally NOT initialized here;
 * it runs in [MainActivity.onCreate] with the launch Intent so debug tokens are preserved.
 */
@HiltAndroidApp
class NexoraApplication : Application()
