package com.rafeeq.shipping.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafeeq.shipping.R
import com.rafeeq.shipping.data.RafeeqViewModel
import com.rafeeq.shipping.model.RafeeqCatalog
import com.rafeeq.shipping.model.Shipment
import com.rafeeq.shipping.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import kotlin.math.roundToInt

@Composable
fun RafeeqTopHeader(isSyncing: Boolean, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.size(44.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.rafeeq_logo),
                    contentDescription = "شعار رفيق",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().padding(4.dp)
                )
            }
            Column {
                Text(
                    text = "رفيق للشحن",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldPrimary
                )
                Text(
                    text = "وسيطك بين اليمن والسعودية",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = CardWhite,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier
                .size(42.dp)
                .clickable(enabled = !isSyncing) { onRefresh() }
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = EmeraldPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "تحديث البيانات",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoteBannerImage(imageUrl: String, fallbackRes: Int, contentDescription: String) {
    var bitmap by remember(imageUrl) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(imageUrl) {
        if (imageUrl.startsWith("http")) {
            bitmap = withContext(Dispatchers.IO) {
                try {
                    URL(imageUrl).openStream().use { BitmapFactory.decodeStream(it) }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun HomeScreen(
    vm: RafeeqViewModel,
    onGoToCreate: () -> Unit,
    onGoToTrack: (String?) -> Unit
) {
    val activeBanners = vm.banners.filter { it.isActive }
    val pagerState = rememberPagerState(pageCount = { maxOf(1, activeBanners.size) })

    val quickCompany = vm.companies.firstOrNull { it.isActive }
    val quickQuote = quickCompany?.let {
        RafeeqCatalog.calculateQuote(
            company = it,
            weightKg = vm.quickCalcWeight.toDouble(),
            lengthCm = 35,
            widthCm = 30,
            heightCm = 25,
            category = RafeeqCatalog.categories.first(),
            fragile = false,
            insured = false,
            declaredValue = 0.0,
            commissionRatePercent = vm.commissionRatePercent,
            minCommission = vm.minCommission
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            RafeeqTopHeader(isSyncing = vm.isSyncing, onRefresh = { vm.syncAll() })
        }

        // Admin Announcement Banner (only if configured in Control Panel)
        if (vm.announcement.isNotBlank()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldSoft.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = vm.announcement,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDarkText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Live Admin-Managed Banners Carousel
        if (activeBanners.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "عروض وإعلانات رفيق",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "محدثة من لوحة التحكم",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        val banner = activeBanners[page]
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { onGoToCreate() }
                        ) {
                            RemoteBannerImage(
                                imageUrl = banner.imageUrl,
                                fallbackRes = if (page % 2 == 0) R.drawable.banner_1 else R.drawable.banner_2,
                                contentDescription = banner.title
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color(0xCC0B1120))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (banner.badge.isNotBlank()) {
                                    Surface(shape = CircleShape, color = TerracottaDeep) {
                                        Text(
                                            text = banner.badge,
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = banner.title,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 24.sp
                                )
                                if (banner.subtitle.isNotBlank()) {
                                    Text(
                                        text = banner.subtitle,
                                        color = Color(0xFFE2E8F0),
                                        fontSize = 12.sp,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }

                    if (activeBanners.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(activeBanners.size) { i ->
                                val active = pagerState.currentPage == i
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(6.dp)
                                        .width(if (active) 24.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (active) EmeraldPrimary else HairlineBorder)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Two Clean Apple-Style Action Cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(140.dp)
                        .clickable { onGoToCreate() },
                    shape = RoundedCornerShape(24.dp),
                    color = EmeraldPrimary
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddBox,
                                contentDescription = "شحنة جديدة",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text("شحنة جديدة", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Text("أرسل بين البلدين", color = Color(0xFFD1FAE5), fontSize = 12.sp)
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(140.dp)
                        .clickable { onGoToTrack(null) },
                    shape = RoundedCornerShape(24.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(TerracottaSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalShipping,
                                contentDescription = "تتبع شحنة",
                                tint = TerracottaDeep,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text("تتبع شحنة", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Text("الوديعة والوصول", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Live Quick Calculator connected to synced company pricing
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("حاسبة سريعة", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            text = "${vm.companies.size} شركات معتمدة",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldPrimary
                        )
                    }

                    Surface(shape = RoundedCornerShape(18.dp), color = PillInputBg) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = CardWhite,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clickable { if (vm.quickCalcWeight > 1) vm.quickCalcWeight-- }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    }
                                }
                                Text("${vm.quickCalcWeight} كجم", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Surface(
                                    shape = CircleShape,
                                    color = CardWhite,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clickable { if (vm.quickCalcWeight < 500) vm.quickCalcWeight++ }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    }
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text("التقدير الشامل", fontSize = 11.sp, color = TextMuted)
                                Text(
                                    text = if (quickQuote != null) "${quickQuote.totalAmount.roundToInt()} ر.س" else "—",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Synced Active Shipments
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("شحناتك النشطة (${vm.shipments.size})", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                if (vm.shipments.isNotEmpty()) {
                    Text(
                        text = "عرض الكل",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldPrimary,
                        modifier = Modifier.clickable { onGoToTrack(null) }
                    )
                }
            }
        }

        if (vm.shipments.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("لا توجد شحنات مسجلة بعد", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            text = "سجّل أول شحنة الآن وستتزامن تلقائياً مع لوحة التحكم السحابية.",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(vm.shipments, key = { it.id }) { shipment ->
                ShipmentSummaryCard(
                    shipment = shipment,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    onClick = { onGoToTrack(shipment.trackingCode) }
                )
            }
        }
    }
}

@Composable
fun ShipmentSummaryCard(
    shipment: Shipment,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(shipment.trackingCode, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                Surface(
                    shape = CircleShape,
                    color = if (shipment.deliveryConfirmed) EmeraldSoft else WarningBg
                ) {
                    Text(
                        text = shipment.status.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (shipment.deliveryConfirmed) EmeraldDarkText else WarningText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(shipment.originCity, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Canvas(modifier = Modifier.weight(1f).height(14.dp)) {
                    val y = size.height / 2f
                    drawLine(Color(0xFFA7F3D0), Offset(10f, y), Offset(size.width - 10f, y), 6f)
                    drawCircle(EmeraldPrimary, 9f, Offset(size.width - 10f, y))
                    drawCircle(
                        if (shipment.deliveryConfirmed) EmeraldPrimary else TerracottaDeep,
                        9f,
                        Offset(10f, y)
                    )
                }
                Text(shipment.destinationCity, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${shipment.companyName} • ${shipment.serviceScope.short}", fontSize = 12.sp, color = TextSecondary)
                Text("${shipment.chargeableWeightKg} كجم", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
            }
        }
    }
}
