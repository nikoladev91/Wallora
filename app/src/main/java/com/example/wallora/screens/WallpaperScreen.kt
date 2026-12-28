package com.example.wallora.screens
import android.util.Log
import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.wallora.model.CategoryRepository
import com.example.wallora.model.CollectionRepository
import com.example.wallora.model.Wallpaper
import com.example.wallora.model.WallpaperAccess
import com.example.wallora.monetization.WallpaperAccessManager
import com.example.wallora.model.WallpaperCollection
import com.example.wallora.model.WallpaperRepository
import com.example.wallora.monetization.AdManager
import com.example.wallora.storage.FavoritesStorage
import androidx.compose.foundation.lazy.items
import com.example.wallora.monetization.AdBanner
import androidx.compose.material3.Divider
import androidx.compose.ui.draw.clip
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import android.os.Build
import java.util.Calendar
import android.app.Activity
import android.content.ContextWrapper
import android.graphics.Bitmap
import androidx.compose.runtime.LaunchedEffect
import com.example.wallora.analytics.AnalyticsManager
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.wallora.analytics.CrashlyticsManager
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import com.example.wallora.ui.theme.WalloraAccent
import com.example.wallora.ui.theme.WalloraBackground
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import com.example.wallora.ui.theme.WalloraSurface
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.delay
import androidx.compose.ui.res.stringResource
import com.example.wallora.R
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import com.example.wallora.storage.saveWallpaperToGallery
import com.example.wallora.storage.setWallpaper
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.wallora.monetization.BillingManager
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.BorderStroke

private fun Context.findActivity(): Activity? {
    var currentContext = this

    while (currentContext is ContextWrapper) {
        if (currentContext is Activity) {
            return currentContext
        }

        currentContext = currentContext.baseContext
    }

    return currentContext as? Activity
}

@Composable
fun WallpaperScreen(
    notificationCollectionId: String? = null,
    onNotificationCollectionHandled: () -> Unit = {}
) {
    val wallpapers = WallpaperRepository.wallpapers
    val categories = CategoryRepository.categories
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val coroutineScope = rememberCoroutineScope()
    val purchasedProducts by
    BillingManager.purchasedProducts.collectAsState()

    val billingPrices by
    BillingManager.prices.collectAsState()

    val billingReady by
    BillingManager.isReady.collectAsState()

    val purchaseStatuses by
    BillingManager.purchaseStatuses.collectAsState()

    val activeProductId by
    BillingManager.activeProductId.collectAsState()
    val preferences = remember {
        context.getSharedPreferences(
            "wallora_preferences",
            android.content.Context.MODE_PRIVATE
        )
    }

    var termsAccepted by remember {
        mutableStateOf(
            preferences.getBoolean("terms_accepted", false)
        )
    }
    LaunchedEffect(Unit) {
        AdManager.loadInterstitial(context)
        AdManager.loadRewarded(context)
    }
    var selectedWallpaper by remember { mutableStateOf<Wallpaper?>(null) }
    var showCollectionScreen by remember { mutableStateOf(false) }
    var returnToCollection by remember { mutableStateOf(false) }
    var selectedCollection by remember {
        mutableStateOf(CollectionRepository.collections.first())
    }
    var selectedTab by remember { mutableStateOf("home") }
    var legalPageUrl by remember { mutableStateOf<String?>(null) }
    var searchText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedTrending by remember { mutableStateOf("Popular") }
    val homeListState = rememberLazyListState()

    var pendingWallpaper by remember { mutableStateOf<Wallpaper?>(null) }
    var pendingFromCollection by remember { mutableStateOf(false) }
    var rewardInProgress by remember { mutableStateOf(false) }

    LaunchedEffect(notificationCollectionId) {

        val collectionId = notificationCollectionId
            ?: return@LaunchedEffect

        CollectionRepository.collections
            .firstOrNull { it.id == collectionId }
            ?.let { collection ->
                selectedCollection = collection
                pendingWallpaper = null
                selectedWallpaper = null
                showCollectionScreen = true
                selectedTab = "home"

                AnalyticsManager.logCollectionOpen(collection.title)
            }

        onNotificationCollectionHandled()
    }

    val favoriteNames = remember {
        mutableStateListOf<String>().apply {
            addAll(FavoritesStorage.loadFavorites(context))
        }
    }

    val filteredWallpapers = filterWallpapers(
        wallpapers = wallpapers,
        searchText = searchText,
        selectedCategory = selectedCategory
    )

    val displayedWallpapers = sortWallpapers(
        wallpapers = filteredWallpapers,
        selectedTrending = selectedTrending
    )

    fun openWallpaper(
        wallpaper: Wallpaper,
        fromCollection: Boolean,
        skipInterstitial: Boolean = false
    ) {
        if (WallpaperAccessManager.isLocked(context, wallpaper)) {

            pendingWallpaper = wallpaper
            pendingFromCollection = fromCollection
            return
        }

        AnalyticsManager.logWallpaperOpen(wallpaper.name)
        CrashlyticsManager.wallpaperOpened(wallpaper.name)

        selectedWallpaper = wallpaper
        returnToCollection = fromCollection
        showCollectionScreen = false

        if (!skipInterstitial && AdManager.shouldShowInterstitial()) {
            context.findActivity()?.let { activity ->
                AdManager.showInterstitialIfReady(activity)
            }
        }
    }
    val language = configuration.locales[0].language
    fun localized(en: String, pl: String, de: String, es: String): String =
        when (language) {
            "pl" -> pl
            "de" -> de
            "es" -> es
            else -> en
        }

    // Prefer the collection the user is browsing; otherwise use the repository.
    val pendingCollection = pendingWallpaper?.let { wallpaper ->
        selectedCollection.takeIf { collection ->
            pendingFromCollection &&
                    !collection.productId.isNullOrBlank() &&
                    collection.wallpapers.any { it.image == wallpaper.image }
        } ?: WallpaperAccessManager.getCollection(wallpaper)
    }
    val pendingProductId = pendingCollection?.productId
        ?.takeIf { it.isNotBlank() }
    val pendingPurchaseStatus = pendingProductId?.let { purchaseStatuses[it] }

    // One access rule for every collection. Never grant a local ad unlock
    // just because a purchase was requested or is pending.
    LaunchedEffect(purchasedProducts, pendingWallpaper, rewardInProgress) {
        val wallpaper = pendingWallpaper ?: return@LaunchedEffect

        if (
            !rewardInProgress &&
            WallpaperAccessManager.isUnlocked(context, wallpaper, purchasedProducts)
        ) {
            val fromCollection = pendingFromCollection
            pendingWallpaper = null
            openWallpaper(wallpaper, fromCollection, skipInterstitial = true)
        }
    }

    // If a refreshed purchase state removes access, close the full-screen view.
    LaunchedEffect(purchasedProducts, selectedWallpaper) {
        val wallpaper = selectedWallpaper ?: return@LaunchedEffect
        if (WallpaperAccessManager.isLocked(context, wallpaper, purchasedProducts)) {
            selectedWallpaper = null
            showCollectionScreen = returnToCollection
        }
    }

    pendingWallpaper?.let { wallpaper ->
        val gold = Color(0xFFE8C477)
        val canWatchAd = wallpaper.access == WallpaperAccess.REWARDED &&
                WallpaperAccessManager.isLocked(context, wallpaper, purchasedProducts)
        val collectionTitle = pendingCollection?.let {
            getLocalizedCollectionTitle(it)
        } ?: localized("Premium wallpaper", "Tapeta premium", "Premium-Hintergrundbild", "Fondo premium")
        val count = pendingCollection?.wallpapers?.size ?: 0
        val price = pendingProductId?.let { billingPrices[it] }

        val purchaseInProgress = pendingProductId != null &&
                (pendingPurchaseStatus == "loading" ||
                        pendingPurchaseStatus == "started" ||
                        (activeProductId == pendingProductId && pendingPurchaseStatus != "pending"))
        val busy = rewardInProgress || purchaseInProgress

        fun dismissUnlockDialog() {
            if (!busy) {
                if (pendingPurchaseStatus != "acknowledgement_error") {
                    pendingProductId?.let { BillingManager.clearPurchaseStatus(it) }
                }
                pendingWallpaper = null
            }
        }

        AlertDialog(
            containerColor = Color(0xFF101010),
            shape = RoundedCornerShape(24.dp),
            onDismissRequest = { dismissUnlockDialog() },
            title = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("♛", color = gold, fontSize = 38.sp)
                    Text(
                        text = collectionTitle,
                        color = gold,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(wallpaper.name, color = Color.White, fontSize = 16.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (canWatchAd) {
                        Text(
                            text = localized(
                                "Unlock this exclusive wallpaper",
                                "Odblokuj ekskluzywną tapetę",
                                "Exklusives Hintergrundbild freischalten",
                                "Desbloquea este fondo exclusivo"
                            ),
                            color = Color.LightGray,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(18.dp))
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !busy && activeProductId == null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = gold,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                val activity = context.findActivity()
                                if (activity != null) {
                                    val fromCollection = pendingFromCollection
                                    rewardInProgress = true

                                    AdManager.showRewarded(
                                        activity = activity,
                                        onRewardEarned = {
                                            WallpaperAccessManager.unlockWithAd(context, wallpaper)
                                        },
                                        onAdUnavailable = {
                                            rewardInProgress = false
                                            Toast.makeText(
                                                context,
                                                localized(
                                                    "Ad unavailable. Please try again.",
                                                    "Reklama niedostępna. Spróbuj ponownie.",
                                                    "Werbung nicht verfügbar. Bitte erneut versuchen.",
                                                    "Anuncio no disponible. Inténtalo de nuevo."
                                                ),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        onAdClosed = {
                                            rewardInProgress = false
                                            if (
                                                pendingWallpaper?.image == wallpaper.image &&
                                                WallpaperAccessManager.isUnlocked(context, wallpaper)
                                            ) {
                                                pendingWallpaper = null
                                                Toast.makeText(
                                                    context,
                                                    localized(
                                                        "Wallpaper unlocked!",
                                                        "Tapeta została odblokowana!",
                                                        "Hintergrundbild freigeschaltet!",
                                                        "¡Fondo desbloqueado!"
                                                    ),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                openWallpaper(
                                                    wallpaper,
                                                    fromCollection,
                                                    skipInterstitial = true
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        ) {
                            Text(
                                text = if (rewardInProgress) {
                                    localized("Please wait…", "Poczekaj…", "Bitte warten…", "Espera…")
                                } else {
                                    localized("▶ Watch ad", "▶ Obejrzyj reklamę", "▶ Werbung ansehen", "▶ Ver anuncio")
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = localized(
                                "Unlock one wallpaper for free",
                                "Odblokuj jedną tapetę za darmo",
                                "Ein Hintergrundbild kostenlos freischalten",
                                "Desbloquea un fondo gratis"
                            ),
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }

                    if (pendingProductId != null && price != null && billingReady) {
                        if (canWatchAd) {
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = localized("OR", "LUB", "ODER", "O"),
                                color = Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !busy &&
                                    activeProductId == null &&
                                    pendingPurchaseStatus !in setOf("pending", "acknowledgement_error", "success", "already_owned"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, gold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = gold),
                            onClick = {
                                context.findActivity()?.let { activity ->
                                    BillingManager.clearPurchaseStatus(pendingProductId)
                                    BillingManager.purchase(activity, pendingProductId)
                                }
                            }
                        ) {
                            Text(
                                text = localized(
                                    "♛ Buy collection – $price",
                                    "♛ Kup kolekcję – $price",
                                    "♛ Kollektion kaufen – $price",
                                    "♛ Comprar colección – $price"
                                ),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = localized(
                                "All $count wallpapers • One-time purchase",
                                "Liczba tapet: $count • Jednorazowy zakup",
                                "Alle $count Hintergrundbilder • Einmalkauf",
                                "Todos los fondos ($count) • Compra única"
                            ),
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    } else if (pendingProductId != null || !canWatchAd) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = localized(
                                "Purchase currently unavailable.",
                                "Zakup jest obecnie niedostępny.",
                                "Kauf derzeit nicht verfügbar.",
                                "Compra no disponible actualmente."
                            ),
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )
                    }

                    val statusMessage = when (pendingPurchaseStatus) {
                        "loading", "started" -> localized(
                            "Opening Google Play…", "Otwieranie Google Play…",
                            "Google Play wird geöffnet…", "Abriendo Google Play…"
                        )
                        "pending" -> localized(
                            "Payment pending", "Oczekiwanie na płatność",
                            "Zahlung ausstehend", "Pago pendiente"
                        )
                        "error", "unavailable" -> localized(
                            "Purchase unavailable. Please try again.",
                            "Zakup niedostępny. Spróbuj ponownie.",
                            "Kauf nicht verfügbar. Bitte erneut versuchen.",
                            "Compra no disponible. Inténtalo de nuevo."
                        )
                        "cancelled" -> localized(
                            "Purchase cancelled", "Zakup anulowany",
                            "Kauf abgebrochen", "Compra cancelada"
                        )
                        "acknowledgement_error" -> localized(
                            "Purchase confirmation delayed. Do not buy again.",
                            "Potwierdzenie zakupu opóźnione. Nie kupuj ponownie.",
                            "Kaufbestätigung verzögert. Nicht erneut kaufen.",
                            "Confirmación de compra demorada. No vuelvas a comprar."
                        )
                        else -> null
                    }

                    if (statusMessage != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(statusMessage, color = gold, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = { dismissUnlockDialog() }
                ) {
                    Text(
                        text = localized("Maybe later", "Może później", "Vielleicht später", "Quizás más tarde"),
                        color = Color.Gray
                    )
                }
            }
        )
    }

    if (showCollectionScreen) {
        CollectionScreen(
            collection = selectedCollection,
            favoriteNames = favoriteNames,
            onWallpaperClick = {
                openWallpaper(it, fromCollection = true)
            },
            onBackClick = {
                selectedWallpaper = null
                showCollectionScreen = false
                selectedTab = "home"
            }
        )
    } else if (selectedWallpaper != null) {
        FullScreenWallpaper(
            wallpaper = selectedWallpaper!!,
            isFavorite = favoriteNames.contains(selectedWallpaper!!.name),
            onFavoriteClick = {
                val wallpaperName = selectedWallpaper!!.name

                if (favoriteNames.contains(wallpaperName)) {
                    favoriteNames.remove(wallpaperName)
                } else {
                    favoriteNames.add(wallpaperName)
                    AnalyticsManager.logFavoriteAdd(wallpaperName)
                }

                FavoritesStorage.saveFavorites(
                    context = context,
                    favorites = favoriteNames.toSet()
                )
            },
            onDownloadClick = {
                val wallpaperToSave = selectedWallpaper
                    ?: return@FullScreenWallpaper

                if (WallpaperAccessManager.isLocked(context, wallpaperToSave)) {
                    selectedWallpaper = null
                    showCollectionScreen = returnToCollection
                    return@FullScreenWallpaper
                }

                val saveWallpaper: () -> Unit = {
                    coroutineScope.launch {
                        if (WallpaperAccessManager.isLocked(context, wallpaperToSave)) {
                            return@launch
                        }
                        val saved = withContext(Dispatchers.IO) {
                            saveWallpaperToGallery(
                                context = context,
                                wallpaper = wallpaperToSave
                            )
                        }

                        if (saved) {
                            AnalyticsManager.logWallpaperDownload(
                                wallpaperToSave.name
                            )
                        }

                        Toast.makeText(
                            context,
                            if (saved) {
                                localized(
                                    "Wallpaper saved successfully",
                                    "Tapeta została zapisana",
                                    "Hintergrundbild gespeichert",
                                    "Fondo guardado correctamente"
                                )
                            } else {
                                localized(
                                    "Could not save wallpaper",
                                    "Nie udało się zapisać tapety",
                                    "Hintergrundbild konnte nicht gespeichert werden",
                                    "No se pudo guardar el fondo"
                                )
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                val activity = context.findActivity()

                if (activity != null) {
                    AdManager.showInterstitialBeforePremiumAction(
                        activity = activity,
                        onFinished = saveWallpaper
                    )
                } else {
                    saveWallpaper()
                }
            },
            onSetWallpaperClick = {

                val wallpaperToSet = selectedWallpaper
                    ?: return@FullScreenWallpaper

                if (WallpaperAccessManager.isLocked(context, wallpaperToSet)) {
                    selectedWallpaper = null
                    showCollectionScreen = returnToCollection
                    return@FullScreenWallpaper
                }

                val setSelectedWallpaper: () -> Unit = {
                    coroutineScope.launch {
                        if (WallpaperAccessManager.isLocked(context, wallpaperToSet)) {
                            return@launch
                        }

                        val success = withContext(Dispatchers.IO) {
                            setWallpaper(
                                context = context,
                                wallpaper = wallpaperToSet
                            )
                        }

                        if (success) {
                            AnalyticsManager.logWallpaperSet(wallpaperToSet.name)
                        }

                        Toast.makeText(
                            context,
                            if (success) {
                                localized(
                                    "Wallpaper set successfully",
                                    "Tapeta została ustawiona",
                                    "Hintergrundbild erfolgreich festgelegt",
                                    "Fondo establecido correctamente"
                                )
                            } else {
                                localized(
                                    "Could not set wallpaper",
                                    "Nie udało się ustawić tapety",
                                    "Hintergrundbild konnte nicht festgelegt werden",
                                    "No se pudo establecer el fondo"
                                )
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                val activity = context.findActivity()

                if (activity != null) {
                    AdManager.showInterstitialBeforePremiumAction(
                        activity = activity,
                        onFinished = setSelectedWallpaper
                    )
                } else {
                    setSelectedWallpaper()
                }
            },
            onBack = {
                selectedWallpaper = null
                showCollectionScreen = returnToCollection
            }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {

                if (legalPageUrl != null) {

                    LegalDocumentScreenNew(
                        url = legalPageUrl!!,
                        onBack = {
                            legalPageUrl = null
                        }
                    )

                } else {

                    when (selectedTab) {

                        "home" -> HomeScreen(
                            wallpapers = displayedWallpapers,
                            allWallpapersCount = wallpapers.size,
                            favoriteNames = favoriteNames,
                            searchText = searchText,
                            selectedCategory = selectedCategory,
                            selectedTrending = selectedTrending,
                            categories = categories.map { it.name },
                            onSearchChange = { searchText = it },
                            onCategoryClick = {
                                selectedCategory = it
                                searchText = ""
                            },
                            onTrendingSelected = { selectedTrending = it },
                            onWallpaperClick = {
                                openWallpaper(it, fromCollection = false)
                            },
                            onFeaturedCollectionClick = { collection ->
                                selectedCollection = collection
                                AnalyticsManager.logCollectionOpen(collection.title)
                                showCollectionScreen = true
                            },
                            onNewCollectionClick = {
                                CollectionRepository.collections
                                    .firstOrNull()
                                    ?.let { collection ->
                                        selectedCollection = collection
                                        AnalyticsManager.logCollectionOpen(collection.title)
                                        showCollectionScreen = true
                                    }
                            },
                            listState = homeListState
                        )
                        "favorites" -> FavoritesScreen(
                            wallpapers = wallpapers.filter {
                                favoriteNames.contains(it.name)
                            },
                            favoriteNames = favoriteNames,
                            onWallpaperClick = {
                                openWallpaper(it, fromCollection = false)
                            }
                        )

                        "settings" -> SettingsScreen(
                            onPrivacyPolicyClick = {
                                val language =
                                    configuration.locales[0].language

                                legalPageUrl = when (language) {
                                    "pl" ->
                                        "https://nikoladev91.github.io/wallora-privacy-policy/privacy-policy-pl.html?v=3"

                                    "de" ->
                                        "https://nikoladev91.github.io/wallora-privacy-policy/privacy-policy-de.html?v=3"

                                    "es" ->
                                        "https://nikoladev91.github.io/wallora-privacy-policy/privacy-policy-es.html?v=3"

                                    else ->
                                        "https://nikoladev91.github.io/wallora-privacy-policy/privacy-policy.html?v=3"
                                }
                            },

                            onTermsOfUseClick = {
                                val language =
                                    configuration.locales[0].language

                                legalPageUrl = when (language) {
                                    "pl" ->
                                        "https://nikoladev91.github.io/wallora-privacy-policy/terms-pl.html?v=1"

                                    "de" ->
                                        "https://nikoladev91.github.io/wallora-privacy-policy/terms-de.html?v=1"

                                    "es" ->
                                        "https://nikoladev91.github.io/wallora-privacy-policy/terms-es.html?v=1"

                                    else ->
                                        "https://nikoladev91.github.io/wallora-privacy-policy/terms.html?v=2"
                                }
                            }
                        )
                    }
                }
            }

            if (legalPageUrl == null) {

                if (selectedTab == "home") {
                    AdBanner(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    )
                }

                BottomMenu(
                    selectedTab = selectedTab,
                    onTabSelected = {
                        selectedTab = it
                    }
                )
            }
        }
    }
}
@Composable

fun HomeScreen(
    wallpapers: List<Wallpaper>,
    allWallpapersCount: Int,
    favoriteNames: List<String>,
    searchText: String,
    selectedCategory: String,
    selectedTrending: String,
    categories: List<String>,
    onSearchChange: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onTrendingSelected: (String) -> Unit,
    onWallpaperClick: (Wallpaper) -> Unit,
    onFeaturedCollectionClick: (WallpaperCollection) -> Unit,
    onNewCollectionClick: () -> Unit,
    listState: LazyListState
) {
    GalleryContent(
        title = "✦ Wallora",
        subtitle = "AI • 4K • AMOLED",
        favoriteInfo = "🔥 New wallpapers every week",
        wallpapers = wallpapers,
        favoriteNames = favoriteNames,
        searchText = searchText,
        selectedCategory = selectedCategory,
        selectedTrending = selectedTrending,
        categories = categories,
        showSearch = true,
        showCategories = true,
        onSearchChange = onSearchChange,
        onCategoryClick = onCategoryClick,
        onTrendingSelected = onTrendingSelected,
        onWallpaperClick = onWallpaperClick,
        onFeaturedCollectionClick = onFeaturedCollectionClick,
        onNewCollectionClick = onNewCollectionClick,
        listState = listState
    )
}
@Composable
fun LegalDocumentScreen(
    url: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WalloraBackground)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onBack() }
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "←",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = stringResource(R.string.back),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { context ->
                android.webkit.WebView(context).apply {
                    settings.javaScriptEnabled = false
                    webViewClient = android.webkit.WebViewClient()
                    loadUrl(url)
                }
            },
            update = { webView ->
                if (webView.url != url) {
                    webView.loadUrl(url)
                }
            }
        )
    }
}

@Composable
fun NewWallpapersBanner(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val newestCollection = CollectionRepository.collections.firstOrNull()
    val isPremium = newestCollection?.let { collection ->
        !collection.productId.isNullOrBlank() ||
                collection.isPremium ||
                collection.wallpapers.any { it.access != WallpaperAccess.FREE }
    } ?: false
    val gold = if (isPremium) Color(0xFFE8C477) else Color(0xFFBFA6FF)
    val previewImage = newestCollection?.let { collection ->
        val coverWallpaper = collection.wallpapers.firstOrNull { it.image == collection.coverImage }
        if (coverWallpaper == null || coverWallpaper.access == WallpaperAccess.FREE) {
            collection.coverImage
        } else {
            collection.wallpapers.firstOrNull { it.access == WallpaperAccess.FREE }?.image
        }
    }
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF0B0B0B))
            .border(
                width = 1.dp,
                color = gold.copy(alpha = 0.65f),
                shape = shape
            )
            .clickable { onClick() }
    ) {

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
        ) {
            if (previewImage != null) {
                Image(
                    painter = painterResource(id = previewImage),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center
                )
            }

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF0B0B0B)
                            ),
                            startY = 180f
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(gold)
                    .padding(
                        horizontal = 12.dp,
                        vertical = 7.dp
                    )
            ) {
                Text(
                    text = if (isPremium) "♛ PREMIUM" else stringResource(R.string.new_this_week),
                    color = Color.Black,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Column(
            modifier = Modifier.padding(
                start = 20.dp,
                end = 20.dp,
                bottom = 20.dp
            )
        ) {

            Text(
                text = title,
                color = gold,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(
                modifier = Modifier.height(6.dp)
            )

            Text(
                text = subtitle,
                color = Color(0xFFD5D5D5),
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(gold)
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${stringResource(R.string.explore_collection)}  →",
                    color = Color.Black,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
@Composable
fun GalleryContent(
    title: String,
    subtitle: String,
    favoriteInfo: String,
    wallpapers: List<Wallpaper>,
    favoriteNames: List<String>,
    searchText: String,
    selectedCategory: String,
    selectedTrending: String,
    categories: List<String>,
    showSearch: Boolean,
    showCategories: Boolean,
    onSearchChange: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onTrendingSelected: (String) -> Unit,
    onWallpaperClick: (Wallpaper) -> Unit,
    onFeaturedCollectionClick: (WallpaperCollection) -> Unit,
    onNewCollectionClick: () -> Unit,
    listState: LazyListState
) {
    val heroWallpaper = remember {
        val allWallpapers = WallpaperRepository.wallpapers
            .filter { it.access == WallpaperAccess.FREE }

        val dailyWallpapers = allWallpapers
            .filter { it.isTopPick }
            .ifEmpty { allWallpapers }

        if (dailyWallpapers.isEmpty()) {
            null
        } else {
            val dayOfYear = Calendar.getInstance()
                .get(Calendar.DAY_OF_YEAR)

            val wallpaperIndex = dayOfYear % dailyWallpapers.size

            dailyWallpapers[wallpaperIndex]
        }
    }

    val newestCollection = CollectionRepository.collections.firstOrNull()

    val searchAliases = mapOf(
        // Cats
        "kot" to "cat",
        "koty" to "cat",
        "kotek" to "cat",
        "kotki" to "cat",
        "kociak" to "cat",
        "kociaki" to "cat",
        "katze" to "cat",
        "katzen" to "cat",
        "gato" to "cat",
        "gatos" to "cat",

        // Cars
        "samochod" to "car",
        "samochody" to "car",
        "auto" to "car",
        "auta" to "car",
        "wagen" to "car",
        "coche" to "car",
        "coches" to "car",

        // Space
        "kosmos" to "space",
        "kosmiczny" to "space",
        "kosmiczne" to "space",
        "weltall" to "space",
        "espacio" to "space",

        // Nature
        "natura" to "nature",
        "przyroda" to "nature",
        "natur" to "nature",
        "naturaleza" to "nature",

        // Forest
        "las" to "forest",
        "lasy" to "forest",
        "wald" to "forest",
        "bosque" to "forest",

        // Autumn
        "jesien" to "autumn",
        "herbst" to "autumn",
        "otono" to "autumn"
    )

    val displayedWallpapers = wallpapers.filter { wallpaper ->

        val rawQuery = searchText.trim().lowercase()

        val normalizedQuery = java.text.Normalizer
            .normalize(rawQuery, java.text.Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")

        println("SEARCH raw=[$rawQuery] normalized=[$normalizedQuery]")

        val cleanQuery = when {
            normalizedQuery.startsWith("jesien") -> "autumn"

            normalizedQuery in listOf(
                "kot", "koty", "kotek", "kotki", "kociak", "kociaki",
                "katze", "katzen", "gato", "gatos"
            ) -> "cat"

            normalizedQuery in listOf(
                "samochod", "samochody", "auto", "auta",
                "wagen", "coche", "coches"
            ) -> "car"

            normalizedQuery in listOf(
                "kosmos", "kosmiczny", "kosmiczne", "weltall", "espacio"
            ) -> "space"

            normalizedQuery in listOf(
                "natura", "przyroda", "natur", "naturaleza"
            ) -> "nature"

            normalizedQuery in listOf(
                "las", "lasy", "wald", "bosque"
            ) -> "forest"

            normalizedQuery in listOf(
                "herbst", "otono"
            ) -> "autumn"

            else -> normalizedQuery
        }

        val matchesSearch =
            cleanQuery.isBlank() ||
                    wallpaper.name.contains(cleanQuery, ignoreCase = true) ||
                    wallpaper.category.contains(cleanQuery, ignoreCase = true) ||
                    wallpaper.tags.any { tag ->
                        tag.contains(cleanQuery, ignoreCase = true)
                    }

        val matchesCategory =
            selectedCategory == "All" ||
                    wallpaper.category == selectedCategory

        matchesSearch && matchesCategory
    }

    LaunchedEffect(searchText, newestCollection, heroWallpaper) {
        if (showSearch && searchText.isNotBlank()) {
            delay(300)
            val searchIndex = 1 +
                    (if (newestCollection != null) 1 else 0) +
                    (if (heroWallpaper != null) 1 else 0)
            listState.animateScrollToItem(index = searchIndex, scrollOffset = -180)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(WalloraBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        item {
            HomeHeader(
                title = title,
                subtitle = subtitle,
                favoriteInfo = favoriteInfo,
                stats = "${WallpaperRepository.wallpapers.size} Wallpapers • ${CollectionRepository.collections.size} Collections"
            )
        }

        if (newestCollection != null) {
            item {
                NewWallpapersBanner(
                    title = getLocalizedCollectionTitle(newestCollection),
                    subtitle = getLocalizedCollectionSubtitle(newestCollection.subtitle),
                    onClick = onNewCollectionClick
                )
            }
        }

        if (heroWallpaper != null) {
            item {
                HeroBanner(
                    wallpaper = heroWallpaper,
                    onExploreClick = {
                        onWallpaperClick(heroWallpaper)
                    }
                )
            }
        }

        if (showSearch) {
            item {
                SearchSection(
                    searchText = searchText,
                    onSearchChange = onSearchChange
                )
            }
        }

        if (showCategories) {
            item {
                CategorySection(
                    categories = categories,
                    selectedCategory = selectedCategory,
                    onCategoryClick = onCategoryClick
                )
            }
        }

        if (searchText.isBlank()) {

            item {
                Text(
                    text = "⭐ ${stringResource(R.string.collections)}",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CollectionRepository.collections.forEach { collection ->
                        Box(
                            modifier = Modifier.width(280.dp)
                        ) {
                            FeaturedCollection(
                                collection = collection,
                                onClick = {
                                    onFeaturedCollectionClick(collection)
                                }
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.explore_wallpapers),
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                TrendingSection(
                    selectedTrending = selectedTrending,
                    onTrendingSelected = onTrendingSelected
                )
            }

            item {
                Spacer(
                    modifier = Modifier.height(20.dp)
                )
            }

        } else {

            item {
                Text(
                    text = stringResource(R.string.search_results),
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (displayedWallpapers.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(48.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = stringResource(R.string.no_wallpapers_found),
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(R.string.try_another_keyword),
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        items(
            items = displayedWallpapers.chunked(2)
        ) { rowWallpapers ->

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {

                rowWallpapers.forEach { wallpaper ->
                    Box(
                        modifier = Modifier.weight(1f)
                    ) {
                        WallpaperCard(
                            wallpaper = wallpaper,
                            isFavorite = favoriteNames.contains(wallpaper.name),
                            onClick = {
                                onWallpaperClick(wallpaper)
                            }
                        )
                    }
                }

                if (rowWallpapers.size == 1) {
                    Spacer(
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
@Composable
fun CategoryButton(
    name: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .padding(end = 8.dp)
            .background(
                color = if (selected) Color(0xFFFFC857) else Color(0xFF222222),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.Black else Color.White,
            modifier = Modifier.size(18.dp)
        )

        Text(
            text = name,
            color = if (selected) Color.Black else Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}



@Composable
fun TrendingChip(
    text: String
) {
    Box(
        modifier = Modifier
            .background(
                color = Color(0xFF1E1E1E),
                shape = RoundedCornerShape(50.dp)
            )
            .padding(
                horizontal = 16.dp,
                vertical = 10.dp
            )
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
