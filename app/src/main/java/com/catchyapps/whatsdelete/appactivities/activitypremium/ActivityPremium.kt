package com.catchyapps.whatsdelete.appactivities.activitypremium

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.catchyapps.whatsdelete.R
import com.catchyapps.whatsdelete.appadsmanager.GoogleMobileAdsConsentManager
import com.catchyapps.whatsdelete.appadsmanager.ShowInterstitial
import com.catchyapps.whatsdelete.appclasseshelpers.MyAppSharedPrefs
import com.catchyapps.whatsdelete.basicapputils.EdgeToEdge.makeEdgeToEdge
import com.catchyapps.whatsdelete.basicapputils.hide
import com.catchyapps.whatsdelete.basicapputils.safeGet
import com.catchyapps.whatsdelete.basicapputils.show
import com.catchyapps.whatsdelete.billing.BillingHelper
import com.catchyapps.whatsdelete.databinding.PremiumScreenBinding
import timber.log.Timber


class ActivityPremium : AppCompatActivity(), BillingHelper.Listener {
    private lateinit var googleMobileAdsConsentManager: GoogleMobileAdsConsentManager

    private lateinit var activityPremiumBinding: PremiumScreenBinding

    private val productId = "lifetime_sub_catchy"
    private var billingHelper: BillingHelper? = null

    private var readyToPurchase = false

    private var appSharedPreferences: MyAppSharedPrefs? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        makeEdgeToEdge()
        activityPremiumBinding = PremiumScreenBinding.inflate(layoutInflater)
        setContentView(activityPremiumBinding.root)
        googleMobileAdsConsentManager = GoogleMobileAdsConsentManager.getInstance(this)


        appSharedPreferences = MyAppSharedPrefs(this)

        initBilling()
        clickListeners()

    }


    private fun clickListeners() {
        activityPremiumBinding.apply {

            btnSubscribe.setOnClickListener {
                applyForSubscription()
            }
            tvContinueWithAd.setOnClickListener {
                if (googleMobileAdsConsentManager.canRequestAds) {
                    goToHome()
                } else {
                    showConsentDialog()
                }


            }

            ivBack.setOnClickListener {
                if (googleMobileAdsConsentManager.canRequestAds) {
                    goToHome()
                } else {
                    showConsentDialog()
                }
            }
        }
    }

    private fun goToHome() {
        finish()
        ShowInterstitial.showInter(this@ActivityPremium)
    }


    private fun showConsentDialog() {
        googleMobileAdsConsentManager.gatherConsent(this) { consentError ->
            if (consentError != null) {
                Timber.d("consent error is ${consentError.errorCode}: ${consentError.message}")
            }

            if (googleMobileAdsConsentManager.isPrivacyOptionsRequired) {
                invalidateOptionsMenu()
            }

            // This sample attempts to load ads using consent obtained in the previous session.
            if (googleMobileAdsConsentManager.canRequestAds) {
                goToHome()
            }
        }

    }

    private fun initBilling() {
        billingHelper = BillingHelper(
            this,
            productId,
            this
        )
        billingHelper?.startConnection()
    }

    override fun onBillingReady() {
        readyToPurchase = true
        billingHelper?.loadProductDetails()
    }

    override fun onProductDetailsLoaded(
        productId: String,
        title: String,
        description: String,
        formattedPrice: String,
        priceAmountMicros: Long,
        priceCurrencyCode: String
    ) {
        Timber.d("product loaded is $productId and product price is $formattedPrice")
        activityPremiumBinding.hProgressbar.hide()
        activityPremiumBinding.tvPrice.text = formattedPrice
    }

    override fun onProductPurchased(productId: String) {
        appSharedPreferences?.setPremium(true)
        showToast("Purchase successful")
    }

    override fun onBillingError(message: String) {
        showToast(message)
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }


    override fun onBackPressed() {
    }

    private fun applyForSubscription() {
        if (!readyToPurchase) {
            showToast("Billing is not ready yet")
            return
        }
        billingHelper?.launchPurchase(this)
    }

    override fun onDestroy() {
        billingHelper?.endConnection()
        billingHelper = null
        super.onDestroy()
    }

}