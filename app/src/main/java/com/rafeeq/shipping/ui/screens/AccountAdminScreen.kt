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
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
                Text("حسابي والمدفوعات", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                Text("ملخص شحناتك وعمولاتك المتزامنة مباشرة مع منصة رفيق.", fontSize = 13.sp, color = TextSecondary)
            }
        }

        // Live Sync Status Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDone,
                            contentDescription = null,
                            tint = if (vm.isConnected) EmeraldPrimary else TextMuted
                        )
                        Column {
                            Text(
                                text = if (vm.isConnected) "متصل مباشرة بلوحة التحكم" else "جاري المزامنة...",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text("rafeeq-cargo.cloud.run", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                    FilledTonalButton(
                        onClick = { vm.syncAll() },
                        shape = CircleShape
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تحديث", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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

        // Live Catalog Summary
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("البيانات المتزامنة من لوحة التحكم", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    InfoRow("شركات الشحن النشطة", "${vm.companies.size} شركة")
                    InfoRow("بنرات الواجهة النشطة", "${vm.banners.size} بنر")
                    InfoRow("الحد الأدنى لعمولة التطبيق", "${vm.minCommission.roundToInt()} ر.س")
                    InfoRow("الدعم الفني", vm.supportPhone)
                }
            }
        }

        // Direct Link to Live Web Backend Admin Control Panel
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = EmeraldPrimary
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("لوحة التحكم الخلفية (للمشرفين)", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Text(
                        text = "أضف شركات الشحن، حدد مبادئ التسعير والوجهات، أو غيّر البنرات من لوحة التحكم السحابية وسيظهر التغيير فوراً في هذا التطبيق.",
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
                        Text("فتح لوحة التحكم السحابية", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.sp, color = TextSecondary)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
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
