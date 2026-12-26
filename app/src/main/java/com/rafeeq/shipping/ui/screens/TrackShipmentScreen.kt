package com.rafeeq.shipping.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafeeq.shipping.data.RafeeqViewModel
import com.rafeeq.shipping.model.RafeeqCatalog
import com.rafeeq.shipping.model.Shipment
import com.rafeeq.shipping.model.ShipmentStatus
import com.rafeeq.shipping.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun TrackShipmentScreen(
    vm: RafeeqViewModel,
    initialCode: String? = null
) {
    val context = LocalContext.current
    var searchCode by remember(initialCode) {
        mutableStateOf(initialCode ?: vm.shipments.firstOrNull()?.trackingCode ?: "")
    }
    var activeShipment by remember(initialCode, vm.shipments.size) {
        mutableStateOf<Shipment?>(
            vm.shipments.find { it.trackingCode.equals(searchCode, ignoreCase = true) }
                ?: vm.shipments.firstOrNull()
        )
    }
    var searching by remember { mutableStateOf(false) }
    var selectedPayMethod by remember { mutableStateOf(RafeeqCatalog.paymentMethods.first().first) }

    val liveShipment = activeShipment?.let { cur ->
        vm.shipments.find { it.trackingCode == cur.trackingCode } ?: cur
    }

    val incomingQuotes = liveShipment?.let { s ->
        vm.quotes.filter { it.shipmentId == s.id || it.trackingCode == s.trackingCode }
    } ?: emptyList()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { RafeeqTopHeader(isSyncing = vm.isSyncing, onRefresh = { vm.syncAll() }) }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("رقم تتبع الشحنة", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                TextField(
                    value = searchCode,
                    onValueChange = { searchCode = it },
                    singleLine = true,
                    placeholder = { Text("أدخل رقم البوليصة (مثال: RFQ-SY-...)") },
                    trailingIcon = {
                        IconButton(onClick = {
                            if (searchCode.isBlank()) return@IconButton
                            searching = true
                            vm.lookupRemoteTracking(searchCode) { found ->
                                activeShipment = found
                                searching = false
                                if (found == null) {
                                    vm.toastMessage = "لم يتم العثور على شحنة برقم $searchCode"
                                }
                            }
                        }) {
                            Icon(Icons.Outlined.Search, contentDescription = "بحث", tint = EmeraldPrimary)
                        }
                    },
                    shape = CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = CardWhite,
                        unfocusedContainerColor = CardWhite,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (searching) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            }
        }

        if (liveShipment == null && !searching) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("ابحث برقم البوليصة لتتبع شحنتك", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text("يمكنك متابعة تسعيرات شركات الشحن وتتبع الشحنة وصور إثبات التسليم هنا.", fontSize = 12.sp, color = TextSecondary, textAlign = TextAlign.Center)
                    }
                }
            }
        }

        if (liveShipment != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(liveShipment.trackingCode, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                            Surface(
                                shape = CircleShape,
                                color = if (liveShipment.deliveryConfirmed) EmeraldSoft else WarningBg
                            ) {
                                Text(
                                    text = liveShipment.status.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (liveShipment.deliveryConfirmed) EmeraldDarkText else WarningText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(liveShipment.originCity, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                            Canvas(modifier = Modifier.weight(1f).height(14.dp)) {
                                val y = size.height / 2f
                                drawLine(Color(0xFFA7F3D0), Offset(10f, y), Offset(size.width - 10f, y), 6f)
                                drawCircle(EmeraldPrimary, 9f, Offset(size.width - 10f, y))
                                drawCircle(
                                    if (liveShipment.deliveryConfirmed) EmeraldPrimary else TerracottaDeep,
                                    9f,
                                    Offset(10f, y)
                                )
                            }
                            Text(liveShipment.destinationCity, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                        }

                        HorizontalDivider(color = HairlineBorder)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("شركة الشحن", fontSize = 11.sp, color = TextMuted)
                                Text(
                                    text = liveShipment.companyName.ifBlank { "بانتظار الاختيار" },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("تاريخ الإيصال المتوقع", fontSize = 11.sp, color = TextMuted)
                                Text(
                                    text = liveShipment.estimatedDeliveryDate.ifBlank { "يُحدد بالتسعيرة" },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("الإجمالي", fontSize = 11.sp, color = TextMuted)
                                Text(
                                    text = if (liveShipment.totalAmount > 0) "${liveShipment.totalAmount.roundToInt()} ر.س" else "—",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EmeraldPrimary
                                )
                            }
                        }

                        // Print / Share Waybill & WhatsApp Receiver Notice
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val waybill = "📦 بوليصة رفيق للشحن\nرقم التتبع: ${liveShipment.trackingCode}\nالمسار: ${liveShipment.originCity} ⟵ ${liveShipment.destinationCity}\nالشركة: ${liveShipment.companyName.ifBlank { "قيد التسعير" }}\nالحالة: ${liveShipment.status.label}\nرابط التتبع: ${RafeeqCatalog.BASE_URL}"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, waybill)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "مشاركة / طباعة البوليصة"))
                                },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("بوليصة الشحن", fontSize = 12.sp)
                            }
                            if (liveShipment.receiverPhone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val digits = liveShipment.receiverPhone.filter { it.isDigit() }
                                        val msg = Uri.encode("مرحباً ${liveShipment.receiverName}، تم تسجيل شحنتك عبر رفيق برقم تتبع ${liveShipment.trackingCode} (${liveShipment.originCity} ⟵ ${liveShipment.destinationCity}).")
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=$msg")))
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("إشعار المستلم واتساب", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Incoming Company Quotes Section (Reverse Auction)
            if (liveShipment.status == ShipmentStatus.AWAITING_QUOTES || liveShipment.status == ShipmentStatus.QUOTE_ACCEPTED) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = CardWhite,
                        border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "تسعيرات شركات الشحن (${incomingQuotes.size})",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldPrimary
                            )
                            if (incomingQuotes.isEmpty()) {
                                Text(
                                    text = "تم إرسال طلبك لشركات الشحن المعتمدة. ستظهر هنا عروض الأسعار وتواريخ الإيصال المتوقعة فور وصولها — اضغط زر التحديث بالأعلى.",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            } else {
                                Text("اختر وسيلة الدفع ثم اعتمد العرض الأنسب:", fontSize = 12.sp, color = TextSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    RafeeqCatalog.paymentMethods.forEach { (id, label) ->
                                        val selected = selectedPayMethod == id
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedPayMethod = id },
                                            label = { Text(label.substringBefore(" ("), fontSize = 10.sp) }
                                        )
                                    }
                                }

                                incomingQuotes.forEach { q ->
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = PillInputBg,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(q.companyName, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                                                    Text("تاريخ الإيصال المتوقع: ${q.estimatedDeliveryDate}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldDarkText)
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text("${q.totalAmount.roundToInt()} ر.س", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = EmeraldPrimary)
                                                    Text("شحن ${q.quotedPrice.roundToInt()} + عمولة ${q.appCommission.roundToInt()}", fontSize = 10.sp, color = TextMuted)
                                                }
                                            }
                                            if (q.notes.isNotBlank()) {
                                                Text(q.notes, fontSize = 11.sp, color = TextSecondary)
                                            }
                                            Button(
                                                onClick = {
                                                    vm.acceptQuoteAndPayRemote(liveShipment.trackingCode, q.id, selectedPayMethod) {}
                                                },
                                                enabled = !vm.isSubmitting,
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("اعتماد التسعيرة والدفع الآن (${q.totalAmount.roundToInt()} ر.س)", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Delivery Proof Photos Section (uploaded by delivery company — no PIN!)
            if (liveShipment.deliveryConfirmed || liveShipment.deliveryProofPhotos.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = EmeraldSoft.copy(alpha = 0.45f),
                        border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Verified, contentDescription = null, tint = EmeraldDarkText)
                                Text("تم تسليم الشحنة وتوثيق صور الإثبات", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = EmeraldDarkText)
                            }
                            if (liveShipment.deliveryProofPhotos.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    liveShipment.deliveryProofPhotos.take(3).forEachIndexed { idx, dataUrl ->
                                        val bmp = remember(dataUrl) { decodeDataUrlBitmap(dataUrl) }
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "صورة إثبات التسليم ${idx + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(92.dp).clip(RoundedCornerShape(14.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Timeline Card
            if (liveShipment.timeline.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = CardWhite,
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("مسار الشحنة", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            liveShipment.timeline.forEach { ev ->
                                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 5.dp)
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(if (ev.isCurrent) TerracottaDeep else EmeraldPrimary)
                                    )
                                    Column {
                                        Text(ev.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        if (ev.subtitle.isNotBlank()) {
                                            Text(ev.subtitle, fontSize = 12.sp, color = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Real Carrier Contact Card
            if (liveShipment.companyPhone.isNotBlank()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = CardWhite,
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(liveShipment.companyName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text("${liveShipment.borderCrossing} • ${liveShipment.companyPhone}", fontSize = 12.sp, color = TextSecondary)
                            }
                            Surface(
                                shape = CircleShape,
                                color = PillInputBg,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clickable {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${liveShipment.companyPhone}")))
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Call, contentDescription = "اتصال بالشركة", tint = EmeraldPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun decodeDataUrlBitmap(dataUrl: String): Bitmap? {
    return try {
        val base64Part = dataUrl.substringAfter("base64,", "")
        if (base64Part.isBlank()) return null
        val bytes = Base64.decode(base64Part, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}
