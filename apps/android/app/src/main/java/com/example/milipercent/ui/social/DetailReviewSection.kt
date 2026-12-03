package com.example.milipercent.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.ui.Navy
import com.example.milipercent.ui.PrimaryDark
import com.example.milipercent.ui.map.MapAsset
import com.example.milipercent.ui.map.MapMuted

@Composable
internal fun DetailReviewSection(businessId: String, state: SharedContentState, onReviews: () -> Unit, onRequestReviewPhoto: (String) -> Unit, modifier: Modifier) {
    val reviews = state.reviews[businessId].orEmpty()
    Column(modifier.fillMaxWidth().testTag("detail_reviews"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MapAsset(R.drawable.detail_figma_reviews, 9.167.dp, 18.333.dp)
            Text(stringResource(R.string.detail_reviews_title), color = Navy, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            TextButton(onClick = onReviews, modifier = Modifier.testTag("detail_write_review")) { Text(stringResource(R.string.detail_write_review), color = PrimaryDark, fontSize = 11.sp) }
        }
        if (reviews.isEmpty()) Text(stringResource(if (state.busy) R.string.detail_reviews_loading else R.string.detail_reviews_empty), color = MapMuted, fontSize = 13.sp, lineHeight = 20.sp, modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(16.dp))
        reviews.take(2).forEach { review ->
            Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(32.dp).background(Color(0xFF14172B), CircleShape), contentAlignment = Alignment.Center) { Text(review.displayName.take(1).ifBlank { "전" }, color = Color(0xFF0CEFD3), fontSize = 14.sp) }
                    Text(review.displayName, color = Navy, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Row { repeat(review.rating.coerceIn(0, 5)) { MapAsset(R.drawable.detail_figma_review_star, 13.333.dp, 12.667.dp) } }
                }
                Text(review.content, color = Color(0xFF4B4D4F), fontSize = 14.sp, lineHeight = 21.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
                if (review.photos.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(review.photos.take(3), key = { it.id }) { photo ->
                        LaunchedEffect(photo.path) { onRequestReviewPhoto(photo.path) }
                        StoreImage("기타", state.photoUrls[photo.path], Modifier.size(80.dp))
                    }
                }
                Text(stringResource(R.string.detail_review_visited, review.visitedOn), color = MapMuted, fontSize = 11.sp)
                if (review.usedBenefit.isNotBlank()) Text(stringResource(R.string.detail_used_benefit, review.usedBenefit), color = MapMuted, fontSize = 11.sp)
            }
        }
        TextButton(onClick = onReviews, modifier = Modifier.testTag("detail_all_reviews")) { Text(stringResource(R.string.detail_all_reviews), color = PrimaryDark, fontSize = 12.sp) }
    }
}
