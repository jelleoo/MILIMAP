package com.example.milipercent.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.data.social.SocialValidation
import com.example.milipercent.ui.Canvas
import com.example.milipercent.ui.MiliSpotUiState
import com.example.milipercent.ui.Navy
import com.example.milipercent.ui.PrimaryDark
import com.example.milipercent.ui.PrimarySoft
import com.example.milipercent.ui.map.MapLocationHeader
import com.example.milipercent.ui.map.MapMuted
import com.example.milipercent.ui.map.MapSystemBars
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Figma 57:1258 / 57:1144. Presentation only; account identities stay in their repositories. */
@Composable
internal fun FigmaAccountScreen(
    core: MiliSpotUiState,
    state: SharedContentState,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String) -> Unit,
    onLogout: () -> Unit,
    onRefresh: () -> Unit,
    onLegacy: () -> Unit,
    onSaved: () -> Unit,
    onMyReviews: () -> Unit,
    onReports: () -> Unit,
    onSettings: () -> Unit,
    onAdmin: () -> Unit,
    onNotifications: () -> Unit,
) {
    MapSystemBars()
    var info by rememberSaveable { mutableStateOf(false) }
    val user = state.user
    val date = state.preferences["discharge"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val days = SocialValidation.daysUntil(date)
    Column(Modifier.fillMaxSize().background(Canvas).testTag("figma_account")) {
        MapLocationHeader(core.locationLabel, state.notifications.any { it.readAt == null }, onSettings, onNotifications, onSettings, showAccount = false)
        LazyColumn(
            Modifier.fillMaxSize().testTag("expanded_account"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (user == null) {
                item(key = "guest-intro") { AccountGuestIntro() }
                item(key = "auth-form") { FigmaAccountForm(state.configured, state.busy, onLogin, onRegister) }
            } else {
                item(key = "title") { Text(stringResource(R.string.account_title), color = Navy, fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold) }
                item(key = "pass") { FigmaAccountCard(user, days, onSettings) { info = true } }
                item(key = "summary") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                        AccountSummary(stringResource(R.string.account_saved), state.favorites.size, state.busy, "account_summary_saved", onSaved, Modifier.weight(1f))
                        AccountSummary(stringResource(R.string.account_reviews), state.myReviews.size, state.busy, "account_summary_reviews", onMyReviews, Modifier.weight(1f))
                        AccountSummary(stringResource(R.string.account_reports), state.reports.size, state.busy, "account_summary_reports", onReports, Modifier.weight(1f))
                    }
                }
                item(key = "activity") {
                    Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(16.dp)) {
                        AccountMenu(stringResource(R.string.account_saved), state.favorites.size.toString(), "account_saved", onSaved)
                        AccountMenu(stringResource(R.string.account_my_reviews), state.myReviews.size.toString(), "account_reviews", onMyReviews)
                        AccountMenu(stringResource(R.string.account_report_history), stringResource(R.string.account_check), "account_reports", onReports)
                        AccountMenu(stringResource(R.string.account_preferences), stringResource(R.string.account_settings), "account_settings", onSettings)
                        // A local administrator is never a shared-server administrator.
                        if (user.isAdmin) AccountMenu(stringResource(R.string.account_admin), stringResource(R.string.account_manage), "account_admin", onAdmin)
                        AccountMenu(stringResource(R.string.account_refresh), if (state.busy) "…" else stringResource(R.string.account_refresh_action), "account_refresh", onRefresh, !state.busy)
                        AccountMenu(stringResource(R.string.account_logout), "", "account_logout", onLogout, !state.busy)
                    }
                }
            }
            item(key = "legacy") {
                Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 4.dp)) {
                    AccountMenu(stringResource(R.string.account_legacy), stringResource(R.string.account_open), "account_legacy", onLegacy)
                }
            }
            item(key = "notice") {
                Text(stringResource(R.string.account_notice), fontSize = 11.sp, lineHeight = 17.sp, color = MapMuted,
                    modifier = Modifier.fillMaxWidth().background(PrimarySoft, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 12.dp))
            }
        }
    }
    if (info) AlertDialog(onDismissRequest = { info = false }, title = { Text(stringResource(R.string.account_preparing)) }, text = { Text(stringResource(R.string.account_unlinked)) }, confirmButton = { TextButton(onClick = { info = false }) { Text(stringResource(R.string.saved_ok)) } })
}

@Composable
private fun AccountSummary(label: String, count: Int, loading: Boolean, tag: String, onClick: () -> Unit, modifier: Modifier) {
    Column(modifier.heightIn(min = 84.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).clickable(onClick = onClick).testTag(tag).padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(if (loading && count == 0) "…" else count.toString(), fontSize = 24.sp, lineHeight = 29.sp, color = PrimaryDark, fontWeight = FontWeight.Bold)
        Text(label, fontSize = 11.sp, lineHeight = 17.sp, color = MapMuted)
    }
}

@Composable
private fun AccountMenu(label: String, trailing: String, tag: String, onClick: () -> Unit, enabled: Boolean = true) {
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(RoundedCornerShape(8.dp)).clickable(enabled = enabled, onClick = onClick).testTag(tag).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, color = if (enabled) Navy else MapMuted, modifier = Modifier.weight(1f))
        Text(trailing, fontSize = 13.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, color = if (enabled) PrimaryDark else MapMuted)
    }
}
