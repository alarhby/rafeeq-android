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
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Settings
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
import com.rafeeq.shipping.model.ServiceScope
import com.rafeeq.shipping.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun AccountAdminScreen(vm: RafeeqViewModel) {
    val context = LocalContext.current
    var newCompanyName by remember { mutableStateOf("") }
    var newBaseFee by remember { mutableStateOf("45") }
    var newPricePerKg by remember { mutableStateOf("12") }
    var newBannerTitle by remember { mutableStateOf("") }
    var newBannerSub by remember { mutableStateOf("") }

    val totalGross = vm.shipments.sumOf { it.totalAmount }
    val totalComm = vm.shipments.sumOf { it.appCommission }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { RafeeqTopHeader(notificationCount = 3) }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("حسابي ولوحة الإدارة", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                Text("إدارة الشركات الوسيطة والبنرات والعمولات لمنظومة رفيق.", fontSize = 13.sp, color = TextSecondary)
            }
        }

        // Executive KPIs (Stitch _5/screen.png)
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard("عمولات رفيق", "${totalComm.roundToInt()} ر.س", "نسبة ${vm.commissionRatePercent}%", EmeraldPrimary, Modifier.weight(1f))
                KpiCard("حجم الشحنات", "${totalGross.roundToInt()} ر.س", "${vm.shipments.size} شحنات", TerracottaDeep, Modifier.weight(1f))
            }
        }

        // Open Full Cloud Web Admin Panel
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                color = EmeraldPrimary
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("لوحة التحكم السحابية الكاملة", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("rafeeq-cargo.cloud.run", fontSize = 12.sp, color = Color(0xFFD1FAE5))
                    }
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://rafeeq-cargo.cloud.run"))
                            context.startActivity(intent)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = EmeraldPrimary)
                    ) {
                        Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("فتح", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        // Manage Banners
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("إدارة بنرات واجهة التطبيق (${vm.banners.size})", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    vm.banners.forEach { b ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(if (b.isActive) "نشط في الموبايل" else "مخفي", fontSize = 11.sp, color = if (b.isActive) EmeraldPrimary else TextMuted)
                            }
                            Switch(
                                checked = b.isActive,
                                onCheckedChange = { vm.toggleBanner(b.id) },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                            )
                        }
                    }
                    HorizontalDivider(color = HairlineBorder)
                    OutlinedTextField(
                        value = newBannerTitle,
                        onValueChange = { newBannerTitle = it },
                        placeholder = { Text("عنوان بنر جديد...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newBannerSub,
                        onValueChange = { newBannerSub = it },
                        placeholder = { Text("وصف مختصر للبنر...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            vm.addBanner(newBannerTitle, newBannerSub, "عرض رفيق")
                            newBannerTitle = ""
                            newBannerSub = ""
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("نشر بنر جديد في الرئيسية", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Manage Shipping Companies
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("شركات الشحن الوسيطة (${vm.companies.size})", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    vm.companies.forEach { c ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(
                                    "${c.serviceScope.short} • ÷${c.volumetricDivisor} • ${c.pricePerKg.roundToInt()} ر.س/كجم",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = c.isActive,
                                onCheckedChange = { vm.toggleCompany(c.id) },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                            )
                        }
                    }
                    HorizontalDivider(color = HairlineBorder)
                    OutlinedTextField(
                        value = newCompanyName,
                        onValueChange = { newCompanyName = it },
                        placeholder = { Text("اسم شركة شحن وسيطة جديدة") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newBaseFee,
                            onValueChange = { newBaseFee = it },
                            label = { Text("رسوم أساسية") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newPricePerKg,
                            onValueChange = { newPricePerKg = it },
                            label = { Text("سعر الكيلو") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            vm.addCompany(
                                name = newCompanyName,
                                scope = ServiceScope.DOOR_TO_DOOR,
                                baseFee = newBaseFee.toDoubleOrNull() ?: 45.0,
                                pricePerKg = newPricePerKg.toDoubleOrNull() ?: 12.0,
                                divisor = 5000
                            )
                            newCompanyName = ""
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaDeep),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إضافة شركة شحن وسيطة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Commission Settings
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Settings, contentDescription = null, tint = EmeraldPrimary)
                        Column {
                            Text("نسبة عمولة تطبيق رفيق", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("تُحتسب تلقائياً في كل بوليصة شحن", fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { if (vm.commissionRatePercent > 1) vm.commissionRatePercent -= 0.5 }) { Text("-") }
                        Text("${vm.commissionRatePercent}%", fontWeight = FontWeight.ExtraBold, color = EmeraldPrimary)
                        OutlinedButton(onClick = { if (vm.commissionRatePercent < 25) vm.commissionRatePercent += 0.5 }) { Text("+") }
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
