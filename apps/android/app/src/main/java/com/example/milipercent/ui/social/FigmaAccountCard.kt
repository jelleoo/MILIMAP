package com.example.milipercent.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.data.social.SharedUser
import com.example.milipercent.ui.Navy
import com.example.milipercent.ui.PrimaryDark
import com.example.milipercent.ui.map.MapAsset
import com.example.milipercent.ui.map.MapMuted

@Composable
internal fun FigmaAccountCard(user: SharedUser, days: Long?, onSettings: () -> Unit, onUnlinked: () -> Unit) {
    Box(Modifier.fillMaxWidth().shadow(1.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(Color.White).testTag("account_profile")) {
        Column(Modifier.fillMaxWidth().heightIn(min = 200.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.background(Color(0xFFFFF5ED), CircleShape).padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            MapAsset(R.drawable.home_figma_pass_tag, 11.02.dp, 14.84.dp)
                            Text(stringResource(R.string.home_pass_tag), fontSize = 10.sp, color = Color(0xFFFF8400))
                        }
                        Text(stringResource(if (user.isAdmin) R.string.account_role_admin else R.string.account_role_shared), color = Color(0xFF14172B), fontSize = 10.sp,
                            modifier = Modifier.background(Color(0xFFEDF0FF), CircleShape).padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    Text(stringResource(R.string.account_greeting, user.displayName), fontSize = 20.sp, lineHeight = 27.sp, fontWeight = FontWeight.Medium, color = Navy, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.account_pass_description), fontSize = 14.sp, lineHeight = 21.sp, color = MapMuted)
                    Text(user.email, color = MapMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(Modifier.width(82.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF1F3F5)).clickable(onClick = onSettings).testTag("account_dday").padding(horizontal = 8.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.home_dday_title), fontSize = 13.sp, lineHeight = 21.sp, color = MapMuted)
                    Text(when { days == null -> stringResource(R.string.home_dday_empty); days > 0 -> "D-$days"; days == 0L -> "D-DAY"; else -> "D+${-days}" },
                        fontSize = if (days == null) 12.sp else 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF403E))
                }
            }
            Row(Modifier.fillMaxWidth().background(Color(0xFFEDF6F2), RoundedCornerShape(8.dp)), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(onClick = onUnlinked).testTag("account_identity_info").padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MapAsset(R.drawable.home_figma_qr, 12.733.dp, 12.733.dp)
                    Text(stringResource(R.string.account_identity), fontSize = 12.sp, lineHeight = 18.sp, color = Navy)
                }
                Text("|", color = Color(0xFFB1B3B5))
                Row(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(onClick = onUnlinked).testTag("account_coupon_info").padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MapAsset(R.drawable.home_figma_coupon, 13.604.dp, 13.604.dp)
                    Text(stringResource(R.string.account_coupons), fontSize = 12.sp, lineHeight = 18.sp, color = Navy)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(6.dp).background(Brush.horizontalGradient(listOf(PrimaryDark, Color(0xFFFF8400)))))
    }
}
