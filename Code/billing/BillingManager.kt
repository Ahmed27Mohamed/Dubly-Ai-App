class BillingManager(
    context: Context,
    private val onProductsLoaded: (subscriptions: List<ProductDetails>, donations: List<ProductDetails>) -> Unit,
    private val onSubscriptionPurchased: (productId: String) -> Unit,
    private val onDonationPurchased: (productId: String) -> Unit,
    private val onError: (String) -> Unit
) : PurchasesUpdatedListener {

    companion object {
        private const val TAG = "BillingManager"
        private const val MONTHLY_BASE_PLAN_ID = "monthly"

        private val SUBSCRIPTION_IDS = listOf(
            "basic_monthly",
            "pro_monthly",
            "premium_monthly"
        )

        private val DONATION_IDS = listOf(
            "donation_2",
            "donation_5",
            "donation_30"
        )
    }

    private val billingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun startConnection(onConnected: () -> Unit = {}) {
        Log.d(TAG, "Starting BillingClient connection...")

        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                Log.d(
                    TAG,
                    "Billing setup finished: " +
                            "responseCode=${billingResult.responseCode}, " +
                            "message=${billingResult.debugMessage}"
                )

                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    onConnected()
                } else {
                    onError(
                        "Billing setup failed. " +
                                "Code=${billingResult.responseCode}, " +
                                "Message=${billingResult.debugMessage}"
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                Log.e(TAG, "Billing service disconnected")
                onError("Google Play Billing disconnected. Please try again.")
            }
        })
    }

    fun queryProducts() {
        if (!billingClient.isReady) {
            Log.e(TAG, "queryProducts() called while BillingClient is not ready")
            onError("Google Play Billing is not ready yet.")
            return
        }

        val subsProducts = SUBSCRIPTION_IDS.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }

        val donationProducts = DONATION_IDS.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }

        Log.d(TAG, "Querying subscriptions: $SUBSCRIPTION_IDS")

        billingClient.queryProductDetailsAsync(
            QueryProductDetailsParams.newBuilder()
                .setProductList(subsProducts)
                .build()
        ) subscriptionQuery@{ billingResult, queryResult ->

            Log.d(
                TAG,
                "Subscriptions response: " +
                        "code=${billingResult.responseCode}, " +
                        "message=${billingResult.debugMessage}"
            )

            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                onError(
                    "Failed to load subscriptions. " +
                            "Code=${billingResult.responseCode}, " +
                            "Message=${billingResult.debugMessage}"
                )
                return@subscriptionQuery
            }

            val subscriptions = queryResult.productDetailsList

            Log.d(TAG, "Subscriptions returned: ${subscriptions.size}")

            subscriptions.forEach { product ->
                val offers = product.subscriptionOfferDetails.orEmpty()

                Log.d(
                    TAG,
                    "Product=${product.productId}, " +
                            "offers=${offers.size}"
                )

                offers.forEach { offer ->
                    val phases = offer.pricingPhases.pricingPhaseList
                    val price = phases.lastOrNull()?.formattedPrice ?: "unknown"

                    Log.d(
                        TAG,
                        "Offer: product=${product.productId}, " +
                                "basePlanId=${offer.basePlanId}, " +
                                "offerId=${offer.offerId}, " +
                                "price=$price, " +
                                "phases=${phases.size}"
                    )
                }
            }

            queryResult.unfetchedProductList.forEach { unfetched ->
                Log.e(
                    TAG,
                    "UNFETCHED: productId=${unfetched.productId}, " +
                            "productType=${unfetched.productType}, " +
                            "statusCode=${unfetched.statusCode}"
                )
            }

            val loadedIds = subscriptions.map { it.productId }.toSet()
            val missingIds = SUBSCRIPTION_IDS.filterNot { it in loadedIds }

            if (missingIds.isNotEmpty()) {
                Log.e(TAG, "Missing subscription products: $missingIds")
            }

            Log.d(TAG, "Querying one-time donation products: $DONATION_IDS")

            billingClient.queryProductDetailsAsync(
                QueryProductDetailsParams.newBuilder()
                    .setProductList(donationProducts)
                    .build()
            ) donationQuery@{ billingResult2, queryResult2 ->

                Log.d(
                    TAG,
                    "Donations response: " +
                            "code=${billingResult2.responseCode}, " +
                            "message=${billingResult2.debugMessage}"
                )

                if (billingResult2.responseCode != BillingClient.BillingResponseCode.OK) {
                    onError(
                        "Failed to load donation products. " +
                                "Code=${billingResult2.responseCode}, " +
                                "Message=${billingResult2.debugMessage}"
                    )
                    return@donationQuery
                }

                val donations = queryResult2.productDetailsList

                Log.d(TAG, "Donations returned: ${donations.size}")

                queryResult2.unfetchedProductList.forEach { unfetched ->
                    Log.e(
                        TAG,
                        "UNFETCHED DONATION: productId=${unfetched.productId}, " +
                                "productType=${unfetched.productType}, " +
                                "statusCode=${unfetched.statusCode}"
                    )
                }

                onProductsLoaded(subscriptions, donations)
            }
        }
    }

    fun launchSubscriptionPurchase(
        activity: Activity,
        productDetails: ProductDetails
    ) {
        if (!billingClient.isReady) {
            onError("Google Play Billing is not ready.")
            return
        }

        val offer = productDetails.subscriptionOfferDetails
            ?.firstOrNull { it.basePlanId == MONTHLY_BASE_PLAN_ID }
            ?: productDetails.subscriptionOfferDetails?.firstOrNull()

        val offerToken = offer?.offerToken

        if (offerToken == null) {
            Log.e(
                TAG,
                "No eligible subscription offer found for ${productDetails.productId}"
            )
            onError(
                "No active monthly offer is available for ${productDetails.productId}."
            )
            return
        }

        Log.d(
            TAG,
            "Launching subscription purchase: " +
                    "product=${productDetails.productId}, " +
                    "basePlanId=${offer.basePlanId}, " +
                    "offerId=${offer.offerId}"
        )

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .setOfferToken(offerToken)
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)

        Log.d(
            TAG,
            "launchBillingFlow result: " +
                    "code=${result.responseCode}, " +
                    "message=${result.debugMessage}"
        )

        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            onError(
                "Could not open Google Play payment. " +
                        "Code=${result.responseCode}, " +
                        "Message=${result.debugMessage}"
            )
        }
    }

    fun launchDonationPurchase(
        activity: Activity,
        productDetails: ProductDetails
    ) {
        if (!billingClient.isReady) {
            onError("Google Play Billing is not ready.")
            return
        }

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)

        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            onError(
                "Could not open Google Play payment. " +
                        "Code=${result.responseCode}, " +
                        "Message=${result.debugMessage}"
            )
        }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?
    ) {
        Log.d(
            TAG,
            "onPurchasesUpdated: " +
                    "code=${billingResult.responseCode}, " +
                    "message=${billingResult.debugMessage}, " +
                    "purchases=${purchases?.size ?: 0}"
        )

        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK &&
            purchases != null
        ) {
            purchases.forEach { handlePurchase(it) }
        } else if (
            billingResult.responseCode != BillingClient.BillingResponseCode.USER_CANCELED
        ) {
            onError(
                "Purchase failed. " +
                        "Code=${billingResult.responseCode}, " +
                        "Message=${billingResult.debugMessage}"
            )
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        Log.d(
            TAG,
            "Handling purchase: " +
                    "state=${purchase.purchaseState}, " +
                    "acknowledged=${purchase.isAcknowledged}, " +
                    "products=${purchase.products}"
        )

        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) {
            return
        }

        val productId = purchase.products.firstOrNull() ?: return

        when (productId) {
            "basic_monthly",
            "pro_monthly",
            "premium_monthly" -> {
                acknowledgeIfNeeded(purchase) {
                    onSubscriptionPurchased(productId)
                }
            }

            "donation_2",
            "donation_5",
            "donation_30" -> {
                consumePurchase(purchase) {
                    onDonationPurchased(productId)
                }
            }
        }
    }

    private fun acknowledgeIfNeeded(
        purchase: Purchase,
        onDone: () -> Unit
    ) {
        if (purchase.isAcknowledged) {
            onDone()
            return
        }

        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()

        billingClient.acknowledgePurchase(params) { result ->
            Log.d(
                TAG,
                "Acknowledge result: " +
                        "code=${result.responseCode}, " +
                        "message=${result.debugMessage}"
            )

            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                onDone()
            } else {
                onError(
                    "Acknowledge failed. " +
                            "Code=${result.responseCode}, " +
                            "Message=${result.debugMessage}"
                )
            }
        }
    }

    private fun consumePurchase(
        purchase: Purchase,
        onDone: () -> Unit
    ) {
        val params = ConsumeParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()

        billingClient.consumeAsync(params) { result, _ ->
            Log.d(
                TAG,
                "Consume result: " +
                        "code=${result.responseCode}, " +
                        "message=${result.debugMessage}"
            )

            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                onDone()
            } else {
                onError(
                    "Consume failed. " +
                            "Code=${result.responseCode}, " +
                            "Message=${result.debugMessage}"
                )
            }
        }
    }

    fun endConnection() {
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }
}
