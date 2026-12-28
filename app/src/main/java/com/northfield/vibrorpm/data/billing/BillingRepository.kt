package com.northfield.vibrorpm.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.northfield.vibrorpm.BuildConfig
import com.northfield.vibrorpm.data.local.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BillingTier {
    FREE,
    PRO,
}

data class BillingPlanOffer(
    val productId: String,
    val isSubscription: Boolean,
    val formattedPrice: String,
    val isHighlightedBestValue: Boolean = false,
)

data class BillingState(
    val tier: BillingTier = BillingTier.FREE,
    val isPlayProActive: Boolean = false,
    val isDebugProPreview: Boolean = false,
    val isPendingPurchase: Boolean = false,
    val isStoreConnected: Boolean = false,
    val offers: List<BillingPlanOffer> = defaultOffers(),
    val statusMessage: String? = null,
) {
    val isPro: Boolean get() = tier == BillingTier.PRO

    companion object {
        const val SKU_MONTHLY = "vibrorpm_pro_monthly"
        const val SKU_YEARLY = "vibrorpm_pro_yearly"
        const val SKU_LIFETIME = "vibrorpm_pro_lifetime"

        fun defaultOffers(): List<BillingPlanOffer> = listOf(
            BillingPlanOffer(SKU_MONTHLY, isSubscription = true, formattedPrice = "$6.99/mo"),
            BillingPlanOffer(
                SKU_YEARLY,
                isSubscription = true,
                formattedPrice = "$49.99/yr",
                isHighlightedBestValue = true,
            ),
            BillingPlanOffer(SKU_LIFETIME, isSubscription = false, formattedPrice = "$79.99"),
        )
    }
}

/**
 * Google Play Billing Library v8.0.0 repository managing Pro subscriptions and lifetime unlock
 * with ON_RESUME purchase reconciliation, pending-purchase safety, and debug-only preview switch.
 */
class BillingRepository(
    context: Context,
    private val preferencesRepository: UserPreferencesRepository,
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(BillingState())
    val state: StateFlow<BillingState> = _state.asStateFlow()

    private val productDetailsMap = mutableMapOf<String, ProductDetails>()
    private val purchaseLock = Any()
    private var hasActiveSubs = false
    private var hasActiveInApp = false
    private var hasPendingSubs = false
    private var hasPendingInApp = false

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build(),
        )
        .enableAutoServiceReconnection()
        .build()

    init {
        scope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                val debugAllowed = BuildConfig.DEBUG && prefs.debugProPreview
                _state.update { current ->
                    val effectiveTier = if (current.isPlayProActive || debugAllowed) {
                        BillingTier.PRO
                    } else {
                        BillingTier.FREE
                    }
                    current.copy(
                        isDebugProPreview = debugAllowed,
                        tier = effectiveTier,
                    )
                }
            }
        }
        connectAndQuery()
    }

    fun connectAndQuery() {
        if (billingClient.isReady) {
            queryProducts()
            reconcilePurchases()
            return
        }
        runCatching {
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                            _state.update { it.copy(isStoreConnected = true) }
                            queryProducts()
                            reconcilePurchases()
                        } else {
                            _state.update { it.copy(isStoreConnected = false) }
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        _state.update { it.copy(isStoreConnected = false) }
                    }
                },
            )
        }
    }

    fun reconcilePurchases() {
        if (!billingClient.isReady) {
            connectAndQuery()
            return
        }
        val subParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(subParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val (hasPro, hasPending) = processPurchases(purchases)
                synchronized(purchaseLock) {
                    hasActiveSubs = hasPro
                    hasPendingSubs = hasPending
                    updateProState(hasActiveSubs || hasActiveInApp, hasPendingSubs || hasPendingInApp)
                }
            }
        }

        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(inAppParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val (hasPro, hasPending) = processPurchases(purchases)
                synchronized(purchaseLock) {
                    hasActiveInApp = hasPro
                    hasPendingInApp = hasPending
                    updateProState(hasActiveSubs || hasActiveInApp, hasPendingSubs || hasPendingInApp)
                }
            }
        }
    }

    private fun queryProducts() {
        val subsList = listOf(BillingState.SKU_MONTHLY, BillingState.SKU_YEARLY).map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val inAppList = listOf(BillingState.SKU_LIFETIME).map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }

        billingClient.queryProductDetailsAsync(
            QueryProductDetailsParams.newBuilder().setProductList(subsList).build(),
        ) { result, detailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                detailsResult.productDetailsList.forEach { pd -> productDetailsMap[pd.productId] = pd }
                refreshOffersFromStore()
            }
        }

        billingClient.queryProductDetailsAsync(
            QueryProductDetailsParams.newBuilder().setProductList(inAppList).build(),
        ) { result, detailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                detailsResult.productDetailsList.forEach { pd -> productDetailsMap[pd.productId] = pd }
                refreshOffersFromStore()
            }
        }
    }

    private fun refreshOffersFromStore() {
        val updated = BillingState.defaultOffers().map { fallback ->
            val pd = productDetailsMap[fallback.productId] ?: return@map fallback
            val price = if (fallback.isSubscription) {
                pd.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.firstOrNull()
                    ?.formattedPrice
                    ?: fallback.formattedPrice
            } else {
                pd.oneTimePurchaseOfferDetails?.formattedPrice ?: fallback.formattedPrice
            }
            fallback.copy(formattedPrice = price)
        }
        _state.update { it.copy(offers = updated) }
    }

    fun launchPurchaseFlow(activity: Activity, productId: String): Boolean {
        val pd = productDetailsMap[productId]
        if (!billingClient.isReady || pd == null) {
            _state.update {
                it.copy(statusMessage = "Google Play Billing unavailable offline. Check connection and try Restore Purchases.")
            }
            return false
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(pd)
        if (pd.productType == BillingClient.ProductType.SUBS) {
            val offerToken = pd.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken != null) {
                productParamsBuilder.setOfferToken(offerToken)
            }
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        return result.responseCode == BillingClient.BillingResponseCode.OK
    }

    fun restorePurchases() {
        connectAndQuery()
        _state.update { it.copy(statusMessage = "Checked Google Play entitlements.") }
    }

    fun setDebugProPreview(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        scope.launch {
            preferencesRepository.setDebugProPreview(enabled)
        }
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val (hasPro, hasPending) = processPurchases(purchases.orEmpty())
                synchronized(purchaseLock) {
                    val mergedPro = hasPro || hasActiveSubs || hasActiveInApp
                    val mergedPending = hasPending || hasPendingSubs || hasPendingInApp
                    updateProState(mergedPro, mergedPending)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update { it.copy(statusMessage = null) }
            }
            else -> {
                _state.update { it.copy(statusMessage = result.debugMessage.ifBlank { "Billing error ${result.responseCode}" }) }
            }
        }
    }

    private fun processPurchases(purchases: List<Purchase>): Pair<Boolean, Boolean> {
        var hasPurchasedPro = false
        var hasPending = false
        val validIds = setOf(
            BillingState.SKU_MONTHLY,
            BillingState.SKU_YEARLY,
            BillingState.SKU_LIFETIME,
        )
        for (purchase in purchases) {
            val matchesPro = purchase.products.any { it in validIds }
            if (!matchesPro) continue
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    hasPurchasedPro = true
                    if (!purchase.isAcknowledged) {
                        val ackParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()
                        billingClient.acknowledgePurchase(ackParams) { ackResult ->
                            if (ackResult.responseCode != BillingClient.BillingResponseCode.OK) {
                                val msg = "Ack pending (${ackResult.responseCode}); tap Restore Purchases."
                                _state.update { it.copy(statusMessage = msg) }
                            }
                        }
                    }
                }
                Purchase.PurchaseState.PENDING -> {
                    hasPending = true
                }
            }
        }
        return hasPurchasedPro to hasPending
    }

    private fun updateProState(playProActive: Boolean, pending: Boolean) {
        _state.update { current ->
            val debugAllowed = BuildConfig.DEBUG && current.isDebugProPreview
            val effectiveTier = if (playProActive || debugAllowed) {
                BillingTier.PRO
            } else {
                BillingTier.FREE
            }
            current.copy(
                isPlayProActive = playProActive,
                isPendingPurchase = pending,
                tier = effectiveTier,
            )
        }
    }
}
