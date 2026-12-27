package com.example.wallora.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wallora.R
import com.example.wallora.model.CollectionRepository
import com.example.wallora.model.WallpaperCollection
import com.example.wallora.model.WallpaperAccess

@Composable
fun FeaturedCollection(
    collection: WallpaperCollection,
    onClick: () -> Unit
) {

    val localizedTitle =
        getLocalizedCollectionTitle(collection)

    val localizedSubtitle =
        getLocalizedCollectionSubtitle(collection.subtitle)

    val isPremiumCollection = collection.isPremium ||
            collection.wallpapers.any {
                it.access != WallpaperAccess.FREE
            }

    val isNewestCollection =
        collection.id ==
                CollectionRepository.collections
                    .firstOrNull()
                    ?.id

    val gold = Color(0xFFEAC875)

    val titleColor = if (isPremiumCollection) {
        gold
    } else {
        Color.White
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(330.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.horizontalGradient(
                    colors = if (isPremiumCollection) {
                        listOf(
                            Color(0xFF080808),
                            Color(0xFF30230F)
                        )
                    } else {
                        listOf(
                            Color(0xFF1A0033),
                            Color(0xFF001F33)
                        )
                    }
                )
            )
            .clickable { onClick() }
            .padding(20.dp)
    ) {

        Column(
            modifier = Modifier.fillMaxWidth()
        ) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {

                Image(
                    painter = painterResource(
                        id = collection.coverImage
                    ),
                    contentDescription = localizedTitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(
                            RoundedCornerShape(18.dp)
                        ),
                    contentScale = ContentScale.Crop
                )

                // PREMIUM / NEW BADGE

                if (isPremiumCollection || isNewestCollection) {

                    Text(
                        text = if (isPremiumCollection) {
                            "♛ PREMIUM"
                        } else {
                            "NEW"
                        },
                        color = Color.Black,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .background(
                                color = if (isPremiumCollection) {
                                    gold
                                } else {
                                    Color(0xFFFFC84A)
                                },
                                shape = RoundedCornerShape(50.dp)
                            )
                            .padding(
                                horizontal = 12.dp,
                                vertical = 6.dp
                            )
                    )
                }
            }

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            // COLLECTION TITLE

            Text(
                text = localizedTitle,
                color = titleColor,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(
                modifier = Modifier.height(4.dp)
            )

            // COLLECTION SUBTITLE

            Text(
                text = localizedSubtitle,
                color = Color.White.copy(
                    alpha = 0.75f
                ),
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(40.dp)
            )

            Spacer(
                modifier = Modifier.weight(1f)
            )

            // EXPLORE COLLECTION

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = stringResource(
                        R.string.explore_collection
                    ),
                    color = titleColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(
                    modifier = Modifier.width(6.dp)
                )

                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = null,
                    tint = titleColor
                )
            }
        }
    }
}