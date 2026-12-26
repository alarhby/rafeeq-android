package com.rafeeq.shipping.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafeeq.shipping.data.RafeeqViewModel
import com.rafeeq.shipping.model.RafeeqCatalog
import com.rafeeq.shipping.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun AccountAdminScreen(vm: RafeeqViewModel) {
    val context = LocalContext.current
    var emailInput by remember(vm.userEmail) { mutableStateOf(vm.userEmail) }
    var phoneInput by remember(vm.userPhone) { mutableStateOf(vm.userPhone) }

    val totalGross = vm.shipments.sumOf { it.totalAmount }
    val totalComm = vm.shipments.sumOf { it.appCommission }
    val deliveredCount = vm.shipments.count { it.deliveryConfirmed }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { RafeeqTopHeader(isSyncing = vm.isSyncing, onRefresh = { vm.syncAll() }) }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("حسابي والإشعارات", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                Text("سجّل دخولك بالإيميل ورقم الجوال للعودة إلى شحناتك وتسعيراتك في أي وقت.", fontSize = 13.sp, color = TextSecondary)
            }
        }

        // Email + Phone Login / Profile Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                border = BorderStroke(1.5.dp, if (vm.isLoggedIn) EmeraldPrimary else HairlineBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Person, contentDescription = null, tint = EmeraldPrimary)
                        Text(
                            text = if (vm.isLoggedIn) "حسابك المسجل في رفيق" else "تسجيل الدخول بالإيميل ورقم الجوال",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                    }

                    if (vm.isLoggedIn) {
                        Surface(shape = RoundedCornerShape(14.dp), color = EmeraldSoft) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("البريد: ${vm.userEmail}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EmeraldDarkText)
                                Text("الجوال: ${vm.userPhone}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EmeraldDarkText)
                            }
                        }
                        OutlinedButton(
                            onClick = { vm.logout(context) },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("تسجيل الخروج / تبديل الحساب", color = ErrorRed, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            label = { Text("البريد الإلكتروني") },
                            placeholder = { Text("example@email.com") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it },
                            label = { Text("رقم الجوال (سعودي أو يمني)") },
                            placeholder = { Text("05XXXXXXXX أو 77XXXXXXX") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { vm.loginWithEmailAndPhone(context, emailInput, phoneInput) {} },
                            enabled = !vm.isSubmitting,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("دخول واسترجاع شحناتي", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // Live Notifications Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Notifications, contentDescription = null, tint = TerracottaDeep)
                            Text("إشعارات الشحنات (${vm.notifications.size})", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                        }
                        TextButton(onClick = { vm.syncAll() }) {
                            Text("تحديث", fontSize = 12.sp)
                        }
                    }

                    if (vm.notifications.isEmpty()) {
                        Text("لا توجد إشعارات حالياً. ستصلك التنبيهات فور وصول التسعيرات أو تحرك الشحنة.", fontSize = 12.sp, color = TextSecondary)
                    } else {
                        vm.notifications.take(8).forEach { n ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (n.isRead) PillInputBg else EmeraldSoft.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(n.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    Text(n.message, fontSize = 11.sp, color = TextSecondary)
                                    Text("بوليصة: ${n.trackingCode}", fontSize = 10.sp, color = EmeraldDarkText, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Real Synced KPIs
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard("إجمالي المدفوعات", "${totalGross.roundToInt()} ر.س", "${vm.shipments.size} شحنات ($deliveredCount مستلمة)", EmeraldPrimary, Modifier.weight(1f))
                KpiCard("عمولة منصة رفيق", "${totalComm.roundToInt()} ر.س", "النسبة المعتمدة ${vm.commissionRatePercent}%", TerracottaDeep, Modifier.weight(1f))
            }
        }

        // Direct Link to Web Portal (Shipping Companies Primary Portal & Admin Panel)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = EmeraldPrimary
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("بوابة شركات الشحن ولوحة التحكم (ويب)", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Text(
                        text = "نظام الويب هو النظام الرئيسي لشركات الشحن لتقديم التسعيرات ومواعيد الإيصال وتأكيد التسليم بصور الإثبات، وللإدارة لتنظيم المنصة.",
                        fontSize = 12.sp,
                        color = Color(0xFFD1FAE5)
                    )
                    Button(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RafeeqCatalog.BASE_URL)))
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = EmeraldPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("فتح بوابة الشركات / لوحة التحكم", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(title: String, value: String, subtitle: String, accent: Color, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 12.sp, color = TextSecondary)
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = accent)
            Text(subtitle, fontSize = 11.sp, color = TextMuted)
        }
    }
}
