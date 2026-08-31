package dev.trooped.tvquickbars.utils

import android.util.Log
import com.revenuecat.purchases.CustomerInfo
import dev.trooped.tvquickbars.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Runtime source of truth for QuickBars Plus entitlement. */
object PlusStatusManager {
    // Master owns Plus through the Play build. A separately signed local build
    // cannot query Play Billing, so preserve that entitlement only for the
    // explicitly branded MegaJarvis variants.
    private val _isPlus = MutableStateFlow(BuildConfig.MEGAJARVIS_BUILD)
    val isPlus = _isPlus.asStateFlow()

    fun update(info: CustomerInfo) {
        _isPlus.value = BuildConfig.MEGAJARVIS_BUILD ||
            info.entitlements["plus"]?.isActive == true
        Log.d("PlusStatus", "Entitlement refresh → isPlus=${_isPlus.value}")
    }
}
