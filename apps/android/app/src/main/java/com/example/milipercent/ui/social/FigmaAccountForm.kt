package com.example.milipercent.ui.social

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.ui.Canvas
import com.example.milipercent.ui.Line
import com.example.milipercent.ui.Navy
import com.example.milipercent.ui.PrimaryBlue
import com.example.milipercent.ui.PrimaryDark
import com.example.milipercent.ui.PrimarySoft
import com.example.milipercent.ui.map.MapAsset
import com.example.milipercent.ui.map.MapMuted

@Composable
internal fun AccountGuestIntro() {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(PrimarySoft)) {
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 8.dp).size(80.dp).alpha(.2f), contentAlignment = Alignment.Center) { MapAsset(R.drawable.account_figma_medal, 52.5.dp, 67.5.dp) }
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MapAsset(R.drawable.account_figma_heart, 13.333.dp, 12.233.dp)
                Text(stringResource(R.string.account_guest_kicker), color = Color(0xFFFF403E), fontSize = 11.sp, lineHeight = 15.sp)
            }
            Text(stringResource(R.string.account_guest_title), fontSize = 20.sp, lineHeight = 27.5.sp, fontWeight = FontWeight.Medium, color = Navy)
            Text(stringResource(R.string.account_guest_body), fontSize = 13.sp, lineHeight = 21.13.sp, color = Color(0xFF4B4D4F))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.background(Canvas, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MapAsset(R.drawable.account_figma_map, 13.333.dp, 12.667.dp)
                    Text(stringResource(R.string.account_guest_nearby), fontSize = 11.sp, color = Color(0xFF4B4D4F))
                }
                Row(Modifier.background(Canvas, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MapAsset(R.drawable.account_figma_calendar, 12.dp, 12.dp)
                    Text(stringResource(R.string.account_guest_leave), fontSize = 11.sp, color = Color(0xFF4B4D4F))
                }
            }
        }
    }
}

/** Same login/register callbacks and consent policy; passwords are never saveable state. */
@Composable
internal fun FigmaAccountForm(configured: Boolean, busy: Boolean, onLogin: (String, String) -> Unit, onRegister: (String, String, String, String) -> Unit) {
    var login by rememberSaveable { mutableStateOf(true) }
    var email by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var privacy by rememberSaveable { mutableStateOf(false) }
    var militaryType by rememberSaveable { mutableStateOf("ACTIVE") }
    Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(horizontal = 20.dp, vertical = 16.dp).testTag("account_form"), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(if (login) R.string.account_login_title else R.string.account_signup_title), fontSize = 20.sp, lineHeight = 29.sp, fontWeight = FontWeight.Medium, color = Navy)
            Text(if (login) "LOGIN" else "JOIN", fontSize = 11.sp, color = PrimaryDark)
        }
        AccountInput(stringResource(R.string.account_email), "milispot@example.com", email, { email = it }, "account_email", !busy, R.drawable.account_figma_mail)
        if (!login) AccountInput(stringResource(R.string.account_name), stringResource(R.string.account_name_hint), name, { name = it }, "account_name", !busy)
        AccountInput(stringResource(R.string.account_password), stringResource(R.string.account_password_hint), password, { password = it }, "account_password", !busy, R.drawable.account_figma_input_lock, password = true)
        if (!login) {
            Text(stringResource(R.string.account_military_choice), fontSize = 12.sp, color = MapMuted)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("ACTIVE" to "현역 장병", "SOCIAL_SERVICE" to "사회복무요원", "CAREER" to "직업군인", "RESERVE" to "예비군", "COMPANION" to "가족·동반인")) { (value, title) ->
                    Pill(title, militaryType == value) { if (!busy) militaryType = value }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(agreed, { agreed = it }, enabled = !busy, modifier = Modifier.testTag("account_consent"))
                Text(stringResource(R.string.account_consent), Modifier.clickable { privacy = true }.testTag("account_privacy"), fontSize = 12.sp, color = Navy)
            }
            Text(stringResource(R.string.account_password_notice), fontSize = 11.sp, lineHeight = 17.sp, color = MapMuted)
        }
        val enabled = !busy && configured && (login || agreed)
        Box(Modifier.fillMaxWidth().background(if (enabled) Navy else PrimarySoft, RoundedCornerShape(8.dp)).padding(bottom = 4.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (enabled) PrimaryBlue else PrimarySoft).clickable(enabled = enabled) {
                if (login) onLogin(email, password) else onRegister(email, name, password, militaryType)
                password = ""
            }.testTag("account_submit").heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                MapAsset(R.drawable.account_figma_button_lock, 13.083.dp, 16.771.dp)
                Text(stringResource(if (busy) R.string.account_processing else if (login) R.string.account_login else R.string.account_signup), color = PrimaryDark, fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(RoundedCornerShape(8.dp)).border(BorderStroke(1.dp, Line), RoundedCornerShape(8.dp)).clickable(enabled = !busy) { login = !login; password = "" }.testTag("account_toggle").padding(10.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(if (login) R.string.account_to_signup else R.string.account_to_login), color = PrimaryDark, fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium)
        }
        if (!configured) Text(stringResource(R.string.account_not_configured), fontSize = 12.sp, lineHeight = 18.sp, color = MapMuted)
    }
    if (privacy) AlertDialog(onDismissRequest = { privacy = false }, title = { Text(stringResource(R.string.account_privacy_title)) }, text = { Text(stringResource(R.string.account_privacy_body)) }, confirmButton = { TextButton(onClick = { privacy = false }) { Text(stringResource(R.string.saved_ok)) } })
}

@Composable
private fun AccountInput(label: String, placeholder: String, value: String, onValue: (String) -> Unit, tag: String, enabled: Boolean, @DrawableRes asset: Int? = null, password: Boolean = false) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 13.sp, lineHeight = 18.85.sp, fontWeight = FontWeight.Medium, color = Navy)
        BasicTextField(value, onValue, enabled = enabled, singleLine = true, textStyle = TextStyle(fontFamily = com.example.milipercent.ui.WantedSans, fontSize = 14.sp, color = Navy), cursorBrush = SolidColor(PrimaryDark),
            keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else if (asset != null) KeyboardType.Email else KeyboardType.Text),
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth().testTag(tag).semantics { contentDescription = label },
            decorationBox = { inner ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).background(Color(0xFFF1F3F5), RoundedCornerShape(8.dp)).padding(horizontal = 13.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (asset != null) Image(painterResource(asset), null, Modifier.size(18.083.dp, if (password) 18.687.dp else 14.75.dp), contentScale = ContentScale.FillBounds)
                    Box(Modifier.weight(1f)) { if (value.isEmpty()) Text(placeholder, fontSize = 14.sp, color = Color(0xFF9A9FA3)); inner() }
                }
            })
    }
}
