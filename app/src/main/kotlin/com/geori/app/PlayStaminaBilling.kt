package com.geori.app

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.*
import com.geori.application.UnlimitedStaminaPort
import com.geori.presentation.StaminaPurchaseState
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow

interface StaminaBilling : UnlimitedStaminaPort {
    val state: StateFlow<StaminaPurchaseState>
    fun refresh(restore: Boolean = false)
    fun buy(activity: Activity)
}

@Module
@InstallIn(SingletonComponent::class)
interface StaminaBillingBinding {
    @Binds fun billing(play: PlayStaminaBilling): StaminaBilling
}

@Singleton
class PlayStaminaBilling @Inject constructor(@ApplicationContext context: Context) : StaminaBilling {
    private val cache = StaminaEntitlementCache(context)
    private val status = MutableStateFlow(StaminaPurchaseState(owned = cache.read()))
    override val state = status.asStateFlow()
    private var connecting = false
    private var querying = false
    private var refreshAgain = false
    private var manualRestore = false
    private var checkout = false
    private var purchaseRevision = 0
    private var product: ProductDetails? = null
    private val acknowledgments = mutableSetOf<String>()
    private val client = BillingClient.newBuilder(context)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .setListener { result, purchases ->
            checkout = false
            when (result.responseCode) {
                BillingClient.BillingResponseCode.OK -> {
                    val completed = purchases.orEmpty().filter(::isCompletedPass)
                    if (completed.isNotEmpty()) {
                        purchaseRevision++
                        updateOwnership(true)
                        status.value = status.value.copy(pending = false, message = null)
                        completed.filterNot { it.isAcknowledged }.forEach(::acknowledge)
                    }
                    refresh()
                }
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> refresh()
                BillingClient.BillingResponseCode.USER_CANCELED -> Unit
                else -> status.value = status.value.copy(message = StaminaPurchaseState.Message.UNAVAILABLE)
            }
        }.build()

    override fun isOwned() = state.value.owned

    override fun refresh(restore: Boolean) {
        manualRestore = manualRestore || restore
        if (restore) status.value = status.value.copy(message = StaminaPurchaseState.Message.CHECKING)
        if (client.isReady) {
            queryOwned()
        } else if (!connecting) {
            connecting = true
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    connecting = false
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) queryOwned()
                    else unavailable()
                }
                override fun onBillingServiceDisconnected() {
                    connecting = false
                }
            })
        }
    }

    private fun queryOwned() {
        if (querying) {
            refreshAgain = true
            return
        }
        querying = true
        val revision = purchaseRevision
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            querying = false
            if (revision != purchaseRevision) {
                refreshAgain = false
                queryOwned()
                return@queryPurchasesAsync
            }
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                unavailable()
            } else {
                val matching = purchases.filter { PRODUCT_ID in it.products }
                val purchased = matching.filter(::isCompletedPass)
                val pending = matching.any { it.purchaseState == Purchase.PurchaseState.PENDING }
                val owned = purchased.isNotEmpty()
                updateOwnership(owned)
                val message = when {
                    pending && !owned -> StaminaPurchaseState.Message.PENDING
                    manualRestore && owned -> StaminaPurchaseState.Message.RESTORED
                    manualRestore -> StaminaPurchaseState.Message.NOT_OWNED
                    status.value.message == StaminaPurchaseState.Message.RESTORED && owned -> status.value.message
                    status.value.message == StaminaPurchaseState.Message.NOT_OWNED && !owned -> status.value.message
                    else -> null
                }
                status.value = status.value.copy(owned = owned, pending = pending, message = message)
                manualRestore = false
                purchased.filterNot { it.isAcknowledged }.forEach(::acknowledge)
                if (!owned && !pending) loadProduct()
            }
            if (refreshAgain) {
                refreshAgain = false
                queryOwned()
            }
        }
    }

    private fun isCompletedPass(purchase: Purchase) =
        PRODUCT_ID in purchase.products && purchase.purchaseState == Purchase.PurchaseState.PURCHASED

    private fun updateOwnership(owned: Boolean) {
        cache.write(owned)
        status.value = status.value.copy(owned = owned)
    }

    private fun acknowledge(purchase: Purchase) {
        if (!acknowledgments.add(purchase.purchaseToken)) return
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
        client.acknowledgePurchase(params) { acknowledgments.remove(purchase.purchaseToken) }
    }

    private fun unavailable() {
        manualRestore = false
        product = null
        status.value = status.value.copy(price = null, message = StaminaPurchaseState.Message.UNAVAILABLE)
    }

    private fun loadProduct() {
        val item = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(PRODUCT_ID).setProductType(BillingClient.ProductType.INAPP).build()
        client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(listOf(item)).build()) { result, details ->
            product = details.productDetailsList.firstOrNull { it.productId == PRODUCT_ID }
                .takeIf { result.responseCode == BillingClient.BillingResponseCode.OK }
            status.value = status.value.copy(price = product?.oneTimePurchaseOfferDetails?.formattedPrice)
        }
    }

    override fun buy(activity: Activity) {
        if (checkout || querying || isOwned() || state.value.pending) return
        val details = product ?: return
        val offer = details.oneTimePurchaseOfferDetails ?: return
        val item = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
        offer.offerToken?.let(item::setOfferToken)
        checkout = true
        val result = client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(item.build())).build())
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            checkout = false
            if (result.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) refresh(true)
            else unavailable()
        }
    }

    companion object {
        const val PRODUCT_ID = "unlimited_stamina"
    }
}
