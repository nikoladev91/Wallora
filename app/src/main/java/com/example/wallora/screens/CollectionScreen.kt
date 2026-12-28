package com.example.wallora.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wallora.R
import com.example.wallora.model.Wallpaper
import com.example.wallora.model.WallpaperAccess
import com.example.wallora.model.WallpaperCollection
import com.example.wallora.monetization.BillingManager
import com.example.wallora.monetization.WallpaperAccessManager
import com.example.wallora.ui.theme.WalloraBackground


@Composable
fun getLocalizedCollectionTitle(
    collection: WallpaperCollection
): String {

    return when (collection.id) {

        "midnight_luxury_vol_1" ->
            stringResource(R.string.collection_midnight_luxury_title)

        "frozen_dreams_vol_1" ->
            stringResource(R.string.collection_frozen_dreams_title)

        "ocean_dreams_vol_1" ->
            stringResource(R.string.collection_ocean_dreams_title)

        "funny_halloween_vol_1" ->
            stringResource(R.string.collection_funny_halloween_title)

        "rainbow_chaos_vol_1" ->
            stringResource(R.string.collection_rainbow_chaos_title)

        "rainy_nights_vol_1" ->
            stringResource(R.string.collection_rainy_nights_title)

        "enchanted_forest_vol_1" ->
            stringResource(R.string.enchanted_forest_title)

        "unicorn_overload_vol_1" ->
            stringResource(R.string.collection_unicorn_overload_title)

        "mystic_cats_vol_1" ->
            stringResource(R.string.collection_mystic_cats_title)

        else -> collection.title
    }
}


@Composable
fun getLocalizedCollectionSubtitle(
    subtitle: String
): String {

    return when (subtitle) {

        "12 Exclusive Black and Gold Wallpapers" ->
            stringResource(R.string.collection_midnight_luxury_subtitle)

        "12 Magical Winter Wallpapers" ->
            stringResource(R.string.collection_frozen_dreams_subtitle)

        "12 Magical Underwater Wallpapers" ->
            stringResource(R.string.collection_ocean_dreams_subtitle)

        "12 Funny, Cute and Spooky Halloween Wallpapers" ->
            stringResource(R.string.collection_funny_halloween_subtitle)

        "Wild, Colorful and Sweet Fantasy Wallpapers" ->
            stringResource(R.string.collection_rainbow_chaos_subtitle)

        "Atmospheric Rainy Night Wallpapers" ->
            stringResource(R.string.collection_rainy_nights_subtitle)

        "Wild, Funny and Chaotic Wallpapers" ->
            stringResource(R.string.collection_tiny_chaos_subtitle)

        "Wild, Colorful and Magical Unicorn Wallpapers" ->
            stringResource(R.string.collection_unicorn_overload_subtitle)

        "12 Mystical and Magical Cat Wallpapers" ->
            stringResource(R.string.collection_mystic_cats_subtitle)

        "Warm Autumn Wallpapers" ->
            stringResource(R.string.collection_autumn_cozy_subtitle)

        "12 Magical Forest Wallpapers" ->
            stringResource(R.string.enchanted_forest_subtitle)

        "12 Original Zodiac Wallpapers" ->
            stringResource(R.string.collection_zodiac_subtitle)

        "12 Cinematic Animal Wallpapers" ->
            stringResource(R.string.collection_dream_animals_subtitle)

        "12 Adorable Animal Wallpapers" ->
            stringResource(R.string.collection_cute_animals_subtitle)

        "10 Magical Places in Poland" ->
            stringResource(R.string.collection_polish_wonders_subtitle)

        "Magical Castles and Enchanted Worlds" ->
            stringResource(R.string.collection_fantasy_realms_subtitle)

        "Cute Baby Dragons in Magical Worlds" ->
            stringResource(R.string.collection_chibi_dragons_subtitle)

        "10 Funny Dinosaur Adventures" ->
            stringResource(R.string.collection_funny_dinosaurs_subtitle)

        "12 Exclusive Space Wallpapers" ->
            stringResource(R.string.collection_cosmic_dreams_subtitle)

        "12 Exclusive Tropical Wallpapers" ->
            stringResource(R.string.collection_tropical_paradise_subtitle)

        "12 Exclusive Hypercar Wallpapers" ->
            stringResource(R.string.collection_hypercars_subtitle)

        "12 Exclusive Mountain Wallpapers" ->
            stringResource(R.string.collection_epic_mountains_subtitle)

        "12 Exclusive Cyberpunk Wallpapers" ->
            stringResource(R.string.collection_cyberpunk_cities_subtitle)

        "10 Delicious Little Monsters" ->
            stringResource(R.string.collection_food_monsters_subtitle)

        else -> subtitle
    }
}


// COLLECTION SCREEN

@Composable
fun CollectionScreen(
    collection: WallpaperCollection,
    favoriteNames: List<String>,
    onWallpaperClick: (Wallpaper) -> Unit,
    onBackClick: () -> Unit
) {

    // Every collection with a product ID is eligible for a one-time purchase.
    val productId = collection.productId?.takeIf { it.isNotBlank() }

    val isPaidCollection = productId != null

    val gold = Color(0xFFE9C477)

    val collectionTitle =
        getLocalizedCollectionTitle(collection)

    val collectionSubtitle =
        getLocalizedCollectionSubtitle(collection.subtitle)

    LazyColumn(

        modifier = Modifier
            .fillMaxSize()
            .background(WalloraBackground)
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 42.dp,
                bottom = 16.dp
            ),

        verticalArrangement = Arrangement.spacedBy(16.dp)

    ) {

        // BACK BUTTON

        item {

            Box(

                modifier = Modifier
                    .background(
                        color = Color(0xFF1E1E1E),
                        shape = RoundedCornerShape(50.dp)
                    )
                    .clickable {
                        onBackClick()
                    }
                    .padding(
                        horizontal = 16.dp,
                        vertical = 10.dp
                    ),

                contentAlignment = Alignment.Center

            ) {

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(
                        modifier = Modifier.width(8.dp)
                    )

                    Text(
                        text = stringResource(R.string.back),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }


        // COLLECTION HEADER

        item {

            Column {

                Text(
                    text = if (isPaidCollection) {
                        "♛ $collectionTitle"
                    } else {
                        collectionTitle
                    },
                    color = if (isPaidCollection) {
                        gold
                    } else {
                        Color.White
                    },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(
                    modifier = Modifier.height(4.dp)
                )

                Text(
                    text = collectionSubtitle,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp
                )
            }
        }


        // PREMIUM PURCHASE SECTION

        if (productId != null) {

            item {

                PremiumCollectionPurchaseCard(
                    productId = productId,
                    collectionTitle = collectionTitle,
                    wallpapers = collection.wallpapers
                )
            }
        }


        // WALLPAPER GRID

        item {

            WallpaperGrid(
                wallpapers = collection.wallpapers,
                favoriteNames = favoriteNames,
                onWallpaperClick = onWallpaperClick
            )
        }
    }
}


// FIND ACTIVITY

private fun Context.findPurchaseActivity(): Activity? {

    var currentContext = this

    while (currentContext is ContextWrapper) {

        if (currentContext is Activity) {
            return currentContext
        }

        val baseContext = currentContext.baseContext

        if (baseContext === currentContext) {
            return null
        }

        currentContext = baseContext
    }

    return null
}


// UNIVERSAL PREMIUM PURCHASE CARD

@Composable
private fun PremiumCollectionPurchaseCard(
    productId: String,
    collectionTitle: String,
    wallpapers: List<Wallpaper>
) {

    val context = LocalContext.current

    val language =
        LocalConfiguration.current.locales[0].language

    val purchasedProducts by
    BillingManager.purchasedProducts.collectAsState()

    val prices by
    BillingManager.prices.collectAsState()

    val billingReady by
    BillingManager.isReady.collectAsState()

    val purchaseStatuses by
    BillingManager.purchaseStatuses.collectAsState()

    val activeProductId by
    BillingManager.activeProductId.collectAsState()

    // Only the status of this collection controls its purchase button.
    val purchaseStatus = purchaseStatuses[productId]
    val isPurchased = productId in purchasedProducts
    val price = prices[productId]

    val wallpaperCount = wallpapers.size
    val lockedWallpapers = wallpapers.filter { wallpaper ->
        WallpaperAccessManager.isLocked(context, wallpaper, purchasedProducts)
    }
    val unlockedCount = wallpaperCount - lockedWallpapers.size
    val hasRewardedWallpapers = lockedWallpapers.any {
        it.access == WallpaperAccess.REWARDED
    }

    val purchaseInProgress =
        purchaseStatus == "loading" ||
                purchaseStatus == "started" ||
                (activeProductId == productId && purchaseStatus != "pending")

    val canPurchase = billingReady &&
            !price.isNullOrBlank() &&
            !purchaseInProgress &&
            activeProductId == null &&
            purchaseStatus !in setOf(
        "pending",
        "acknowledgement_error",
        "success",
        "already_owned"
    )

    val gold = Color(0xFFE9C477)

    val shape = RoundedCornerShape(20.dp)


    fun localized(
        en: String,
        pl: String,
        de: String,
        es: String
    ): String {

        return when (language) {

            "pl" -> pl
            "de" -> de
            "es" -> es
            else -> en
        }
    }


    // Keep progress visible even if Google Play is temporarily unavailable.

    Column(

        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = Color(0xFF101010),
                shape = shape
            )
            .border(
                width = 1.dp,
                color = gold.copy(alpha = 0.65f),
                shape = shape
            )
            .padding(20.dp),

        horizontalAlignment = Alignment.CenterHorizontally

    ) {

        Text(
            text = if (isPurchased) "✓" else "♛",
            color = gold,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(

            text = if (isPurchased) {

                localized(
                    "Collection unlocked",
                    "Kolekcja odblokowana",
                    "Kollektion freigeschaltet",
                    "Colección desbloqueada"
                )

            } else if (unlockedCount == wallpaperCount && wallpaperCount > 0) {

                localized(
                    "All wallpapers unlocked",
                    "Wszystkie tapety odblokowane",
                    "Alle Hintergrundbilder freigeschaltet",
                    "Todos los fondos desbloqueados"
                )

            } else {

                localized(
                    "Unlock the entire collection",
                    "Odblokuj całą kolekcję",
                    "Ganze Kollektion freischalten",
                    "Desbloquea toda la colección"
                )
            },

            color = gold,
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = collectionTitle,
            color = Color.LightGray,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = localized(
                "$unlockedCount / $wallpaperCount wallpapers unlocked",
                "Odblokowane tapety: $unlockedCount / $wallpaperCount",
                "$unlockedCount / $wallpaperCount Hintergrundbilder freigeschaltet",
                "Fondos desbloqueados: $unlockedCount / $wallpaperCount"
            ),
            color = gold,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(16.dp))

        // PURCHASED COLLECTION

        if (isPurchased) {

            Text(

                text = localized(
                    "You have access to all $wallpaperCount wallpapers.",
                    "Masz dostęp do całej kolekcji ($wallpaperCount tapet).",
                    "Du hast Zugriff auf alle $wallpaperCount Hintergrundbilder.",
                    "Tienes acceso a los $wallpaperCount fondos."
                ),

                color = Color.LightGray,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )

        } else {


            // PURCHASE BENEFITS

            val benefits = listOf(

                localized(
                    "Access to all $wallpaperCount wallpapers",
                    "Dostęp do całej kolekcji ($wallpaperCount tapet)",
                    "Zugriff auf alle $wallpaperCount Hintergrundbilder",
                    "Acceso a los $wallpaperCount fondos"
                ),

                localized(
                    "No ads required to unlock wallpapers",
                    "Bez reklam odblokowujących tapety",
                    "Keine Werbung zum Freischalten nötig",
                    "Sin anuncios para desbloquear fondos"
                ),

                localized(
                    "One-time purchase",
                    "Jednorazowa płatność",
                    "Einmaliger Kauf",
                    "Compra única"
                ),

                localized(
                    "Restore with the same Google Play account",
                    "Przywracanie zakupu na tym samym koncie Google Play",
                    "Wiederherstellung mit demselben Google-Play-Konto",
                    "Restauración con la misma cuenta de Google Play"
                )
            )


            Column(

                modifier = Modifier.fillMaxWidth(),

                verticalArrangement =
                    Arrangement.spacedBy(10.dp)

            ) {

                benefits.forEach { benefit ->

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Text(
                            text = "✓",
                            color = gold,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.width(10.dp))

                        Text(
                            text = benefit,
                            color = Color.White,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))


            // PURCHASE BUTTON

            Button(

                modifier = Modifier.fillMaxWidth(),

                enabled = canPurchase,

                shape = RoundedCornerShape(12.dp),

                colors = ButtonDefaults.buttonColors(
                    containerColor = gold,
                    contentColor = Color.Black
                ),

                onClick = {

                    context.findPurchaseActivity()
                        ?.let { activity ->

                            BillingManager.clearPurchaseStatus(productId)

                            BillingManager.purchase(
                                activity,
                                productId
                            )
                        }
                }

            ) {

                Text(

                    text = when {
                        purchaseInProgress -> localized(
                            "Please wait…", "Proszę czekać…",
                            "Bitte warten…", "Espera…"
                        )

                        purchaseStatus == "pending" -> localized(
                            "Payment pending", "Oczekiwanie na płatność",
                            "Zahlung ausstehend", "Pago pendiente"
                        )

                        purchaseStatus == "acknowledgement_error" ||
                                purchaseStatus == "success" ||
                                purchaseStatus == "already_owned" -> localized(
                            "Checking purchase", "Sprawdzanie zakupu",
                            "Kauf wird geprüft", "Verificando compra"
                        )

                        !billingReady || price.isNullOrBlank() -> localized(
                            "Purchase unavailable", "Zakup niedostępny",
                            "Kauf nicht verfügbar", "Compra no disponible"
                        )

                        else -> localized(
                            "♛ Buy collection – $price",
                            "♛ Kup kolekcję – $price",
                            "♛ Kollektion kaufen – $price",
                            "♛ Comprar colección – $price"
                        )
                    },

                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            if (hasRewardedWallpapers) {
                Spacer(Modifier.height(10.dp))

                Text(
                    text = localized(
                        "You can also unlock individual wallpapers by watching ads.",
                        "Możesz również odblokowywać pojedyncze tapety, oglądając reklamy.",
                        "Du kannst einzelne Hintergrundbilder auch durch Werbung freischalten.",
                        "También puedes desbloquear fondos individuales viendo anuncios."
                    ),
                    color = Color.Gray,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Billing messages are scoped to this product, never another collection.
        val statusMessage = when (purchaseStatus) {
            "pending" -> localized(
                "Payment pending",
                "Oczekiwanie na płatność",
                "Zahlung ausstehend",
                "Pago pendiente"
            )
            "error", "unavailable" -> if (!isPurchased) localized(
                "Purchase unavailable. Please try again.",
                "Zakup niedostępny. Spróbuj ponownie.",
                "Kauf derzeit nicht verfügbar. Bitte erneut versuchen.",
                "Compra no disponible. Inténtalo de nuevo."
            ) else null
            "cancelled" -> if (!isPurchased) localized(
                "Purchase cancelled",
                "Zakup anulowany",
                "Kauf abgebrochen",
                "Compra cancelada"
            ) else null
            "acknowledgement_error" -> localized(
                "Purchase confirmation delayed. Do not buy again.",
                "Potwierdzenie zakupu opóźnione. Nie kupuj ponownie.",
                "Kaufbestätigung verzögert. Nicht erneut kaufen.",
                "Confirmación de compra demorada. No vuelvas a comprar."
            )
            "success", "already_owned" -> if (!isPurchased) localized(
                "Checking purchase. Please wait.",
                "Sprawdzanie zakupu. Poczekaj.",
                "Kauf wird geprüft. Bitte warten.",
                "Verificando compra. Espera."
            ) else null
            else -> if (!isPurchased && activeProductId != null && activeProductId != productId) localized(
                "Another purchase is in progress.",
                "Trwa zakup innej kolekcji.",
                "Ein anderer Kauf läuft bereits.",
                "Hay otra compra en curso."
            ) else if (!isPurchased && (!billingReady || price.isNullOrBlank())) localized(
                "Google Play purchase is currently unavailable. Try again later.",
                "Zakup w Google Play jest obecnie niedostępny. Spróbuj później.",
                "Der Kauf über Google Play ist derzeit nicht verfügbar. Versuche es später erneut.",
                "La compra en Google Play no está disponible. Inténtalo más tarde."
            ) else null
        }

        if (statusMessage != null) {
            Spacer(Modifier.height(12.dp))

            Text(
                text = statusMessage,
                color = gold,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
