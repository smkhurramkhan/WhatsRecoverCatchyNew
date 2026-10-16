package com.catchyapps.whatsdelete.billing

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
import timber.log.Timber

class BillingHelper(
    context: Context,
    private val productId: String,
    private val listener: Listener,
) : PurchasesUpdatedListener {

    interface Listener {

        fun onBillingReady()

        fun onProductDetailsLoaded(
            productId: String,
            title: String,
            description: String,
            formattedPrice: String,
            priceAmountMicros: Long,
            priceCurrencyCode: String,
        )

        fun onProductPurchased(productId: String)

        fun onBillingError(message: String)
    }

    private val billingClient: BillingClient =
        BillingClient.newBuilder(context.applicationContext)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build()
            )
            .build()

    private var isReady = false

    fun startConnection() {

        if (billingClient.isReady) {
            isReady = true

            listener.onBillingReady()

            restorePurchases()

            return
        }

        billingClient.startConnection(
            object : BillingClientStateListener {

                override fun onBillingSetupFinished(
                    billingResult: BillingResult
                ) {

                    if (
                        billingResult.responseCode ==
                        BillingClient.BillingResponseCode.OK
                    ) {

                        isReady = true

                        listener.onBillingReady()

                        restorePurchases()

                    } else {

                        isReady = false

                        listener.onBillingError(
                            "Billing setup failed: ${billingResult.debugMessage}"
                        )
                    }
                }

                override fun onBillingServiceDisconnected() {

                    isReady = false

                    Timber.w(
                        "Billing service disconnected"
                    )
                }
            }
        )
    }

    fun endConnection() {

        isReady = false

        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }

    /**
     * Load product details including price.
     *
     * This does NOT launch the purchase screen.
     */
    fun loadProductDetails() {

        if (!isReady || !billingClient.isReady) {

            listener.onBillingError(
                "Billing is not ready yet"
            )

            return
        }

        val productList = listOf(
            QueryProductDetailsParams.Product
                .newBuilder()
                .setProductId(productId)
                .setProductType(
                    BillingClient.ProductType.INAPP
                )
                .build()
        )

        val params =
            QueryProductDetailsParams
                .newBuilder()
                .setProductList(productList)
                .build()

        billingClient.queryProductDetailsAsync(
            params
        ) { billingResult, productDetailsResult ->

            if (
                billingResult.responseCode !=
                BillingClient.BillingResponseCode.OK
            ) {

                listener.onBillingError(
                    "Failed to load product: " +
                            billingResult.debugMessage
                )

                return@queryProductDetailsAsync
            }

            val productDetails =
                productDetailsResult
                    .productDetailsList
                    .firstOrNull()

            if (productDetails == null) {

                listener.onBillingError(
                    "Product not found: $productId"
                )

                return@queryProductDetailsAsync
            }

            val offerDetails =
                productDetails.oneTimePurchaseOfferDetails

            if (offerDetails == null) {

                listener.onBillingError(
                    "No offer available for $productId"
                )

                return@queryProductDetailsAsync
            }

            val formattedPrice =
                offerDetails.formattedPrice

            val priceAmountMicros =
                offerDetails.priceAmountMicros

            val priceCurrencyCode =
                offerDetails.priceCurrencyCode


            listener.onProductDetailsLoaded(
                productId = productDetails.productId,
                title = productDetails.title,
                description = productDetails.description,
                formattedPrice = formattedPrice,
                priceAmountMicros = priceAmountMicros,
                priceCurrencyCode = priceCurrencyCode,
            )
        }
    }

    fun launchPurchase(activity: Activity) {

        if (!isReady || !billingClient.isReady) {

            listener.onBillingError(
                "Billing is not ready yet"
            )

            return
        }

        val productList = listOf(
            QueryProductDetailsParams.Product
                .newBuilder()
                .setProductId(productId)
                .setProductType(
                    BillingClient.ProductType.INAPP
                )
                .build()
        )

        val params =
            QueryProductDetailsParams
                .newBuilder()
                .setProductList(productList)
                .build()

        billingClient.queryProductDetailsAsync(
            params
        ) { billingResult, productDetailsResult ->

            if (
                billingResult.responseCode !=
                BillingClient.BillingResponseCode.OK
            ) {

                listener.onBillingError(
                    "Failed to load product: " +
                            billingResult.debugMessage
                )

                return@queryProductDetailsAsync
            }

            val productDetails =
                productDetailsResult
                    .productDetailsList
                    .firstOrNull()

            if (productDetails == null) {

                listener.onBillingError(
                    "Product not found: $productId"
                )

                return@queryProductDetailsAsync
            }

            launchBillingFlow(
                activity = activity,
                productDetails = productDetails
            )
        }
    }

    private fun launchBillingFlow(
        activity: Activity,
        productDetails: ProductDetails,
    ) {

        val offerDetails =
            productDetails.oneTimePurchaseOfferDetails

        if (offerDetails == null) {

            listener.onBillingError(
                "No offer available for $productId"
            )

            return
        }

        val offerToken =
            offerDetails.offerToken

        if (offerToken?.isEmpty() == true) {

            listener.onBillingError(
                "No offer token available for $productId"
            )

            return
        }

        val productDetailsParams =
            offerToken?.let {
                BillingFlowParams.ProductDetailsParams
                    .newBuilder()
                    .setProductDetails(productDetails)
                    .setOfferToken(it)
            }?.build()

        val flowParams =
            BillingFlowParams
                .newBuilder()
                .setProductDetailsParamsList(
                    listOf(productDetailsParams)
                )
                .build()

        val result =
            billingClient.launchBillingFlow(
                activity,
                flowParams
            )

        if (
            result.responseCode !=
            BillingClient.BillingResponseCode.OK
        ) {

            listener.onBillingError(
                "Unable to launch purchase: " +
                        result.debugMessage
            )
        }
    }

    private fun restorePurchases() {

        val params =
            QueryPurchasesParams
                .newBuilder()
                .setProductType(
                    BillingClient.ProductType.INAPP
                )
                .build()

        billingClient.queryPurchasesAsync(
            params
        ) { billingResult, purchases ->

            if (
                billingResult.responseCode !=
                BillingClient.BillingResponseCode.OK
            ) {


                return@queryPurchasesAsync
            }

            handlePurchases(purchases)
        }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?,
    ) {

        when (billingResult.responseCode) {

            BillingClient.BillingResponseCode.OK -> {

                if (!purchases.isNullOrEmpty()) {
                    handlePurchases(purchases)
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {

                Timber.d(
                    "Purchase canceled by user"
                )
            }

            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {

                restorePurchases()
            }

            else -> {

                listener.onBillingError(
                    "Purchase failed: " +
                            billingResult.debugMessage
                )
            }
        }
    }

    private fun handlePurchases(
        purchases: List<Purchase>
    ) {

        purchases.forEach { purchase ->

            if (!purchase.products.contains(productId)) {
                return@forEach
            }

            if (
                purchase.purchaseState !=
                Purchase.PurchaseState.PURCHASED
            ) {
                return@forEach
            }

            if (!purchase.isAcknowledged) {

                acknowledgePurchase(purchase)

            } else {

                listener.onProductPurchased(
                    productId
                )
            }
        }
    }

    private fun acknowledgePurchase(
        purchase: Purchase
    ) {

        val params =
            AcknowledgePurchaseParams
                .newBuilder()
                .setPurchaseToken(
                    purchase.purchaseToken
                )
                .build()

        billingClient.acknowledgePurchase(
            params
        ) { billingResult ->

            if (
                billingResult.responseCode ==
                BillingClient.BillingResponseCode.OK
            ) {

                listener.onProductPurchased(
                    productId
                )

            } else {

                listener.onBillingError(
                    "Acknowledge failed: " +
                            billingResult.debugMessage
                )
            }
        }
    }
}