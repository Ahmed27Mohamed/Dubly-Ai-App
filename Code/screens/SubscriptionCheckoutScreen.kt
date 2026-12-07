enum class PlanType {
    Personality,
    LongVideo,
    YoutubeBusiness,
    Free
}

data class PlanUiModel(
    val type: PlanType,
    val title: String,
    val monthlyPrice: String,
    val saveLabel: String,
    val features: List<String>
)

private fun productPrice(
    products: List<ProductDetails>,
    productId: String
): String {
    val product = products.firstOrNull { it.productId == productId } ?: return "Unavailable"

    val offer = product.subscriptionOfferDetails
        ?.firstOrNull { it.basePlanId == "monthly" }
        ?: product.subscriptionOfferDetails?.firstOrNull()
        ?: return "Unavailable"

    return offer.pricingPhases.pricingPhaseList
        .lastOrNull()
        ?.formattedPrice
        ?: "Unavailable"
}

@SuppressLint("RememberReturnType")
@Composable
fun SubscriptionCheckoutScreen(
    navController: NavController,
    viewModel: SubscriptionViewModel
) {
    val context = LocalContext.current
    val activity = context as Activity

    var selectedPlan by remember { mutableStateOf<PlanType?>(null) }
    var currentUserPlan by remember { mutableStateOf<PlanType?>(null) }
    var isLoadingPlan by remember { mutableStateOf(true) }

    var subscriptionProducts by remember {
        mutableStateOf<List<ProductDetails>>(emptyList())
    }

    var billingError by remember { mutableStateOf<String?>(null) }
    var isBillingLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        viewModel.observeUserPlan()
    }

    val billingManager = remember {
        BillingManager(
            context = context,
            onProductsLoaded = { subscriptions, _ ->
                subscriptionProducts = subscriptions
                isBillingLoading = false

                if (subscriptions.isEmpty()) {
                    billingError = "Google Play returned no subscription products."
                } else {
                    billingError = null
                }
            },
            onSubscriptionPurchased = { productId ->
                val uid = FirebaseAuth.getInstance().currentUser?.uid

                if (uid == null) {
                    billingError = "Payment succeeded, but no signed-in user was found."
                } else {
                    FirebaseDatabase.getInstance().reference
                        .child("users")
                        .child(uid)
                        .updateChildren(
                            mapOf(
                                "plan" to productId,
                                "updatedAt" to System.currentTimeMillis()
                            )
                        )
                        .addOnSuccessListener {
                            billingError = null
                        }
                        .addOnFailureListener {
                            billingError =
                                "Payment succeeded, but saving the plan failed: ${it.message}"
                        }
                }
            },
            onDonationPurchased = {},
            onError = {
                isBillingLoading = false
                billingError = it
            }
        )
    }

    DisposableEffect(Unit) {
        billingManager.startConnection {
            billingManager.queryProducts()
        }

        onDispose {
            billingManager.endConnection()
        }
    }

    val selectedSubscriptionProduct: ProductDetails? = remember(
        selectedPlan,
        subscriptionProducts
    ) {
        when (selectedPlan) {
            PlanType.Personality ->
                subscriptionProducts.firstOrNull { it.productId == "basic_monthly" }

            PlanType.LongVideo ->
                subscriptionProducts.firstOrNull { it.productId == "pro_monthly" }

            PlanType.YoutubeBusiness ->
                subscriptionProducts.firstOrNull { it.productId == "premium_monthly" }

            PlanType.Free,
            null -> null
        }
    }

    LaunchedEffect(Unit) {
        try {
            val uid = FirebaseAuth.getInstance().currentUser?.uid

            if (uid != null) {
                val snapshot = FirebaseDatabase.getInstance().reference
                    .child("users")
                    .child(uid)
                    .get()
                    .await()

                val planFromFirebase = snapshot.child("plan")
                    .getValue(String::class.java)
                    ?.trim()
                    ?.lowercase()

                val mappedPlan = when (planFromFirebase) {
                    "basic_monthly" -> PlanType.Personality
                    "pro_monthly" -> PlanType.LongVideo
                    "premium_monthly" -> PlanType.YoutubeBusiness
                    "free" -> PlanType.Free
                    else -> PlanType.Free
                }

                val mappedPlan2 = when (planFromFirebase) {
                    "basic_monthly" -> PlanType.Personality
                    "pro_monthly" -> PlanType.LongVideo
                    "premium_monthly" -> PlanType.YoutubeBusiness
                    "free" -> PlanType.Personality
                    else -> PlanType.Personality
                }

                currentUserPlan = mappedPlan
                selectedPlan = mappedPlan2
            } else {
                currentUserPlan = PlanType.Free
                selectedPlan = PlanType.Personality
            }
        } catch (_: Exception) {
            currentUserPlan = PlanType.Free
            selectedPlan = PlanType.Personality
        } finally {
            isLoadingPlan = false
        }
    }

    if (isLoadingPlan) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val selectedPlanValue = selectedPlan ?: PlanType.Personality
    val currentUserPlanValue = currentUserPlan ?: PlanType.Free

    val plans = remember(subscriptionProducts) {
        listOf(
            PlanUiModel(
                type = PlanType.Personality,
                title = "Basic",
                monthlyPrice = productPrice(
                    subscriptionProducts,
                    "basic_monthly"
                ),
                saveLabel = "Plan 1",
                features = listOf(
                    "Global Reach",
                    "For Beginners",
                    "And Ai Ads Reels",
                    "3000 Point"
                )
            ),
            PlanUiModel(
                type = PlanType.LongVideo,
                title = "Pro",
                monthlyPrice = productPrice(
                    subscriptionProducts,
                    "pro_monthly"
                ),
                saveLabel = "Plan 2",
                features = listOf(
                    "Global Reach",
                    "For Professional",
                    "YouTuber",
                    "6000 Point"
                )
            ),
            PlanUiModel(
                type = PlanType.YoutubeBusiness,
                title = "Premium",
                monthlyPrice = productPrice(
                    subscriptionProducts,
                    "premium_monthly"
                ),
                saveLabel = "Plan 3",
                features = listOf(
                    "Global Reach",
                    "For Companies",
                    "For Mass Production",
                    "12000 Point"
                )
            )
        )
    }

    val selectedPlanData = plans.first { it.type == selectedPlanValue }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .systemBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Upgrade to Premium",
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )

            Text(
                text = "Monthly • Auto-renewing",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp)

        if (isBillingLoading) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Loading prices from Google Play...",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }

        plans.forEach { plan ->
            SubscriptionPlanCard(
                plan = plan,
                selected = selectedPlan == plan.type,
                onClick = {
                    selectedPlan = plan.type
                }
            )

            Spacer(modifier = Modifier.height(10.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))

        FeaturesCard(
            features = selectedPlanData.features
        )

        Spacer(modifier = Modifier.height(16.dp))

        SubscriptionActionButton(
            selectedPlan = selectedPlanValue,
            currentPlan = currentUserPlanValue,
            paymentReady = selectedPlanSubscriptionIsReady(
                selectedPlan = selectedPlanValue,
                selectedSubscriptionProduct = selectedSubscriptionProduct
            ),
            onContinue = {
                val product = selectedSubscriptionProduct

                if (selectedPlanValue == PlanType.Free) return@SubscriptionActionButton

                if (product == null) {
                    billingError =
                        "This plan is not available from Google Play yet."
                    return@SubscriptionActionButton
                }

                billingManager.launchSubscriptionPurchase(
                    activity = activity,
                    productDetails = product
                )
            }
        )
    }
}

private fun selectedPlanSubscriptionIsReady(
    selectedPlan: PlanType,
    selectedSubscriptionProduct: ProductDetails?
): Boolean {
    return selectedPlan != PlanType.Free &&
            selectedSubscriptionProduct != null &&
            selectedSubscriptionProduct.subscriptionOfferDetails
                ?.any { it.basePlanId == "monthly" } == true
}

@Composable
private fun SubscriptionPlanCard(
    plan: PlanUiModel,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.tertiary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.Transparent
                },
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlanSelectionIndicator(selected = selected)

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = plan.title,
                    color = contentColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .background(
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = plan.saveLabel,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = plan.monthlyPrice,
                color = contentColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PlanSelectionIndicator(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .background(
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                shape = RoundedCornerShape(4.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun FeaturesCard(
    features: List<String>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Includes:",
                color = MaterialTheme.colorScheme.tertiary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(14.dp))

            features.forEachIndexed { index, featureText ->
                FeatureItem(text = featureText)

                if (index != features.lastIndex) {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
private fun FeatureItem(
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.tertiary,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SubscriptionActionButton(
    selectedPlan: PlanType,
    currentPlan: PlanType,
    paymentReady: Boolean,
    onContinue: () -> Unit
) {
    val isCurrentPlan = selectedPlan == currentPlan
    val isFreePlan = selectedPlan == PlanType.Free

    val buttonText = when {
        isCurrentPlan -> "Current Plan"
        isFreePlan -> "Free Plan"
        paymentReady -> "Continue to Payment"
        else -> "Payment Unavailable"
    }

    Button(
        onClick = onContinue,
        enabled = !isCurrentPlan && !isFreePlan && paymentReady,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Text(
            text = buttonText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
