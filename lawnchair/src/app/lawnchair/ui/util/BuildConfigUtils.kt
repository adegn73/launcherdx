package app.lawnchair.ui.util

import com.android.launcher3.BuildConfig

fun isPlayStoreFlavor(): Boolean = BuildConfig.FLAVOR_channel == "play"

fun isSimpleFlavor(): Boolean = BuildConfig.FLAVOR_channel == "launcherdxsimple"
