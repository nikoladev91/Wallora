
package com.example.wallora.monetization

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.*
import com.example.wallora.model.CollectionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object BillingManager {

    private const val TAG = "BillingManager"

    // Temporary backward compatibility
    const val MIDNIGHT_LUXURY = "midnight_luxury_unlock"

    // Automatically detect all purchasable collections
    private val productIds: List<String>
        get() = CollectionRepository.productIds

    private var billingClient: BillingClient? = null

    private var isConnecting = false

    private val _isReady = MutableStateFlow(false)
    val isReady = _isReady.asStateFlow()

    private val _prices =
        MutableStateFlow<Map<String, String>>(emptyMap())

    val prices = _prices.asStateFlow()

    private val _purchasedProducts =
        MutableStateFlow<Set<String>>(emptySet())

    val purchasedProducts =
        _purchasedProducts.asStateFlow()

    // Individual status for each product
    private val _purchaseStatuses =
        MutableStateFlow<Map<String, String>>(emptyMap())

    val purchaseStatuses =
        _purchaseStatuses.asStateFlow()

    // Temporary backward compatibility
    private val _purchaseStatus =
        MutableStateFlow("")

    val purchaseStatus =
        _purchaseStatus.asStateFlow()

    // Only one purchase flow at a time
    private val _activeProductId =
        MutableStateFlow<String?>(null)

    val activeProductId =
        _activeProductId.asStateFlow()

    private val processingTokens =
        java.util.Collections.synchronizedSet(
            mutableSetOf<String>()
        )


    // PURCHASE STATUS MANAGEMENT

    private fun setPurchaseStatus(
        productId: String,
        status: String
    ) {

        _purchaseStatuses.update {
            it + (productId to status)
        }

        _purchaseStatus.value = status
    }


    fun getPurchaseStatus(
        productId: String
    ): String {

        return _purchaseStatuses.value[productId]
            ?: ""
    }


    private fun finishPurchaseFlow(
        productId: String,
        status: String
    ) {

        setPurchaseStatus(productId, status)

        _activeProductId.compareAndSet(
            productId,
            null
        )
    }


    // INITIALIZATION

    fun initialize(context: Context) {

        if (productIds.isEmpty()) return

        if (billingClient?.isReady == true) {

            _isReady.value = true

            refreshPurchases()
            loadProducts()

            return
        }

        if (isConnecting) return

        if (billingClient == null) {

            billingClient = BillingClient
                .newBuilder(context.applicationContext)

                .setListener { result, purchases ->

                    val activeId = _activeProductId.value

                    when (result.responseCode) {

                        BillingClient.BillingResponseCode.OK -> {

                            if (purchases.isNullOrEmpty()) {

                                activeId?.let {
                                    finishPurchaseFlow(
                                        it,
                                        "error"
                                    )
                                }

                            } else {

                                purchases.forEach {
                                    handlePurchase(it)
                                }

                                activeId?.let { id ->

                                    if (
                                        purchases.none {
                                            id in it.products
                                        }
                                    ) {
                                        finishPurchaseFlow(
                                            id,
                                            "error"
                                        )
                                    }
                                }
                            }
                        }

                        BillingClient.BillingResponseCode.USER_CANCELED -> {

                            activeId?.let {
                                finishPurchaseFlow(
                                    it,
                                    "cancelled"
                                )
                            }
                        }

                        BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {

                            activeId?.let {
                                finishPurchaseFlow(
                                    it,
                                    "already_owned"
                                )
                            }

                            refreshPurchases()
                        }

                        else -> {

                            activeId?.let {
                                finishPurchaseFlow(
                                    it,
                                    "error"
                                )
                            }

                            Log.e(
                                TAG,
                                result.debugMessage
                            )
                        }
                    }
                }

                .enablePendingPurchases(
                    PendingPurchasesParams
                        .newBuilder()
                        .enableOneTimeProducts()
                        .build()
                )

                .enableAutoServiceReconnection()

                .build()
        }

        isConnecting = true

        billingClient?.startConnection(

            object : BillingClientStateListener {

                override fun onBillingSetupFinished(
                    result: BillingResult
                ) {

                    isConnecting = false

                    if (
                        result.responseCode ==
                        BillingClient.BillingResponseCode.OK
                    ) {

                        _isReady.value = true

                        loadProducts()
                        refreshPurchases()

                    } else {

                        _isReady.value = false
                        _prices.value = emptyMap()

                        Log.e(
                            TAG,
                            result.debugMessage
                        )
                    }
                }


                override fun onBillingServiceDisconnected() {

                    isConnecting = false

                    _isReady.value = false

                    _prices.value = emptyMap()

                    _activeProductId.value?.let {
                        finishPurchaseFlow(
                            it,
                            "unavailable"
                        )
                    }
                }
            }
        )
    }


    // PRODUCT QUERY

    private fun createProductQuery(
        ids: List<String>
    ): QueryProductDetailsParams {

        val products = ids.map { id ->

            QueryProductDetailsParams.Product
                .newBuilder()
                .setProductId(id)
                .setProductType(
                    BillingClient.ProductType.INAPP
                )
                .build()
        }

        return QueryProductDetailsParams
            .newBuilder()
            .setProductList(products)
            .build()
    }


    // LOAD ALL PRODUCT PRICES

    fun loadProducts() {

        val client = billingClient ?: return

        val ids = productIds

        if (ids.isEmpty()) {

            _prices.value = emptyMap()

            return
        }

        if (!client.isReady) return

        _isReady.value = true

        // Split larger catalogs into smaller batches
        val batches = ids.chunked(20)

        val loadedPrices =
            mutableMapOf<String, String>()

        fun loadBatch(index: Int) {

            if (index >= batches.size) {

                _prices.value = loadedPrices.toMap()

                return
            }

            client.queryProductDetailsAsync(

                createProductQuery(
                    batches[index]
                )

            ) { result, response ->

                if (
                    result.responseCode ==
                    BillingClient.BillingResponseCode.OK
                ) {

                    response.productDetailsList
                        .forEach { product ->

                            val offer = product
                                .oneTimePurchaseOfferDetailsList
                                ?.firstOrNull()

                            offer?.let {

                                loadedPrices[
                                    product.productId
                                ] = it.formattedPrice
                            }
                        }

                } else {

                    Log.e(
                        TAG,
                        result.debugMessage
                    )
                }

                loadBatch(index + 1)
            }
        }

        loadBatch(0)
    }


    // PRODUCT HELPERS

    fun getPrice(
        productId: String
    ): String? {

        return _prices.value[productId]
    }


    fun isPurchased(
        productId: String
    ): Boolean {

        return productId in _purchasedProducts.value
    }


    fun isProductAvailable(
        productId: String
    ): Boolean {

        return _isReady.value &&
                productId in productIds &&
                _prices.value.containsKey(productId)
    }


    fun isPurchaseInProgress(): Boolean {

        return _activeProductId.value != null
    }


    // START PURCHASE

    fun purchase(
        activity: Activity,
        productId: String
    ) {

        if (productId !in productIds) {

            setPurchaseStatus(
                productId,
                "unavailable"
            )

            return
        }

        if (isPurchased(productId)) {

            setPurchaseStatus(
                productId,
                "already_owned"
            )

            return
        }

        if (getPurchaseStatus(productId) == "pending") {
            return
        }

        val client = billingClient

        if (client == null || !client.isReady) {

            setPurchaseStatus(
                productId,
                "unavailable"
            )

            initialize(activity)

            return
        }

        if (
            !_activeProductId.compareAndSet(
                null,
                productId
            )
        ) {
            return
        }

        setPurchaseStatus(
            productId,
            "loading"
        )

        client.queryProductDetailsAsync(

            createProductQuery(
                listOf(productId)
            )

        ) { result, response ->

            val product = response.productDetailsList
                .firstOrNull {
                    it.productId == productId
                }

            val offer = product
                ?.oneTimePurchaseOfferDetailsList
                ?.firstOrNull()

            if (
                result.responseCode !=
                BillingClient.BillingResponseCode.OK ||
                product == null ||
                offer == null
            ) {

                finishPurchaseFlow(
                    productId,
                    "unavailable"
                )

                return@queryProductDetailsAsync
            }

            val productParams =
                BillingFlowParams.ProductDetailsParams
                    .newBuilder()
                    .setProductDetails(product)
                    .apply {

                        offer.offerToken?.let { token ->
                            setOfferToken(token)
                        }
                    }
                    .build()

            val flowParams = BillingFlowParams
                .newBuilder()
                .setProductDetailsParamsList(
                    listOf(productParams)
                )
                .build()

            activity.runOnUiThread {

                if (_activeProductId.value != productId) {
                    return@runOnUiThread
                }

                if (
                    activity.isFinishing ||
                    activity.isDestroyed
                ) {

                    finishPurchaseFlow(
                        productId,
                        "cancelled"
                    )

                    return@runOnUiThread
                }

                setPurchaseStatus(
                    productId,
                    "started"
                )

                val launchResult =
                    client.launchBillingFlow(
                        activity,
                        flowParams
                    )

                when (launchResult.responseCode) {

                    BillingClient.BillingResponseCode.OK -> {
                        // Wait for Google Play callback
                    }

                    BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {

                        finishPurchaseFlow(
                            productId,
                            "already_owned"
                        )

                        refreshPurchases()
                    }

                    BillingClient.BillingResponseCode.USER_CANCELED -> {

                        finishPurchaseFlow(
                            productId,
                            "cancelled"
                        )
                    }

                    else -> {

                        finishPurchaseFlow(
                            productId,
                            "error"
                        )

                        Log.e(
                            TAG,
                            launchResult.debugMessage
                        )
                    }
                }
            }
        }
    }


    // REFRESH AND RESTORE PURCHASES

    fun refreshPurchases() {

        val client = billingClient ?: return

        if (!client.isReady) return

        _isReady.value = true

        val params = QueryPurchasesParams
            .newBuilder()
            .setProductType(
                BillingClient.ProductType.INAPP
            )
            .build()

        client.queryPurchasesAsync(params) {
                result, purchases ->

            if (
                result.responseCode ==
                BillingClient.BillingResponseCode.OK
            ) {

                val validIds = productIds.toSet()

                val ownedProducts = purchases
                    .filter {

                        it.purchaseState ==
                                Purchase.PurchaseState.PURCHASED
                    }
                    .flatMap { it.products }
                    .filter { it in validIds }
                    .toSet()

                val pendingProducts = purchases
                    .filter {

                        it.purchaseState ==
                                Purchase.PurchaseState.PENDING
                    }
                    .flatMap { it.products }
                    .filter { it in validIds }
                    .toSet()

                // Replace ownership with the current Play result
                _purchasedProducts.value = ownedProducts

                // Clear outdated purchase statuses
                _purchaseStatuses.update { statuses ->

                    statuses.filter { (id, status) ->

                        when (status) {

                            "pending" ->
                                id in pendingProducts

                            "success",
                            "already_owned",
                            "acknowledgement_error" ->
                                id in ownedProducts

                            else -> true
                        }
                    }
                }

                purchases.forEach {
                    handlePurchase(it)
                }

                if (
                    _activeProductId.value == null &&
                    _purchaseStatus.value == "pending" &&
                    pendingProducts.isEmpty()
                ) {
                    _purchaseStatus.value = ""
                }

            } else {

                // Do not remove access because of a network error
                Log.e(
                    TAG,
                    result.debugMessage
                )
            }
        }
    }


    fun restorePurchases(context: Context) {

        if (billingClient?.isReady == true) {

            refreshPurchases()

        } else {

            initialize(context)
        }
    }


    // PROCESS PURCHASE

    private fun handlePurchase(
        purchase: Purchase
    ) {

        val validProducts = purchase.products
            .filter { it in productIds }

        if (validProducts.isEmpty()) return

        when (purchase.purchaseState) {

            Purchase.PurchaseState.PENDING -> {

                validProducts.forEach { productId ->

                    finishPurchaseFlow(
                        productId,
                        "pending"
                    )
                }
            }

            Purchase.PurchaseState.PURCHASED -> {

                // Temporary client-side entitlement.
                // Server-side verification must be added
                // before enabling real purchases.

                _purchasedProducts.update {
                    it + validProducts
                }

                if (purchase.isAcknowledged) {

                    validProducts.forEach { productId ->

                        finishPurchaseFlow(
                            productId,
                            "success"
                        )
                    }

                    return
                }

                val client = billingClient

                if (client == null || !client.isReady) {

                    validProducts.forEach { productId ->

                        finishPurchaseFlow(
                            productId,
                            "acknowledgement_error"
                        )
                    }

                    return
                }

                val token = purchase.purchaseToken

                if (!processingTokens.add(token)) {
                    return
                }

                val params =
                    AcknowledgePurchaseParams
                        .newBuilder()
                        .setPurchaseToken(token)
                        .build()

                client.acknowledgePurchase(params) { result ->

                    processingTokens.remove(token)

                    val status = if (
                        result.responseCode ==
                        BillingClient.BillingResponseCode.OK
                    ) {

                        "success"

                    } else {

                        Log.e(
                            TAG,
                            result.debugMessage
                        )

                        "acknowledgement_error"
                    }

                    validProducts.forEach { productId ->

                        finishPurchaseFlow(
                            productId,
                            status
                        )
                    }
                }
            }

            else -> {

                validProducts.forEach { productId ->

                    finishPurchaseFlow(
                        productId,
                        "error"
                    )
                }
            }
        }
    }


    // CLEAR PURCHASE STATUS

    fun clearPurchaseStatus(
        productId: String
    ) {

        val status = getPurchaseStatus(productId)

        if (
            status == "pending" ||
            _activeProductId.value == productId
        ) {
            return
        }

        _purchaseStatuses.update {
            it - productId
        }
    }


    // Temporary backward compatibility

    fun clearPurchaseStatus() {

        _purchaseStatus.value = ""
    }
}
