
package com.example.wallora.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wallora.model.Wallpaper
import com.example.wallora.model.WallpaperAccess
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.wallora.monetization.BillingManager
import com.example.wallora.monetization.WallpaperAccessManager
@Composable
fun WallpaperCard(
    wallpaper: Wallpaper,
    isFavorite: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    val purchasedProducts by
    BillingManager.purchasedProducts.collectAsState()

    val isLocked = WallpaperAccessManager.isLocked(
        context = context,
        wallpaper = wallpaper,
        purchasedProducts = purchasedProducts
    )

    val showRewardedBadge =
        isLocked &&
                wallpaper.access == WallpaperAccess.REWARDED

    val showPremiumBadge =
        isLocked &&
                wallpaper.access == WallpaperAccess.PREMIUM
    val gold = Color(0xFFE9C477)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF151515)
        ),
        border = if (isLocked) {
            BorderStroke(1.5.dp, gold)
        } else {
            null
        }
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {

            // WALLPAPER IMAGE

            Image(
                painter = painterResource(id = wallpaper.image),
                contentDescription = wallpaper.name,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isLocked) {
                            Modifier.blur(8.dp)
                        } else {
                            Modifier
                        }
                    ),
                contentScale = ContentScale.Crop
            )

            // LOCKED WALLPAPER OVERLAY

            if (isLocked) {

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Color.Black.copy(alpha = 0.45f)
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Text(
                        text = "🔒",
                        fontSize = 34.sp
                    )

                    Text(
                        text = "PREMIUM",
                        color = gold,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    )

                    if (showRewardedBadge) {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = gold,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(
                                    horizontal = 18.dp,
                                    vertical = 7.dp
                                )
                        ) {
                            Text(
                                text = "▶",
                                color = Color.Black,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // PREMIUM CROWN

            if (isLocked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(
                            horizontal = 10.dp,
                            vertical = 5.dp
                        )
                ) {
                    Text(
                        text = "♛",
                        color = gold,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // FAVORITE BADGE

            if (isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(50.dp)
                        )
                        .padding(
                            horizontal = 9.dp,
                            vertical = 6.dp
                        )
                ) {
                    Text(
                        text = "❤",
                        color = Color.Red,
                        fontSize = 17.sp
                    )
                }
            }

            // WALLPAPER NAME

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Color.Black.copy(alpha = 0.78f)
                    )
                    .padding(
                        horizontal = 10.dp,
                        vertical = 10.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = wallpaper.name,
                    color = if (isLocked) gold else Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
