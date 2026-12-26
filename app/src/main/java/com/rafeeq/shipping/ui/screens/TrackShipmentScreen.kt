package com.rafeeq.shipping.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafeeq.shipping.data.RafeeqViewModel
import com.rafeeq.shipping.model.Shipment
import com.rafeeq.shipping.ui.theme.*

@Composable
fun TrackShipmentScreen(
    vm: RafeeqViewModel,
    initialCode: String? = null
) {
    val context = LocalContext.current
    var searchCode by remember(initialCode) {
        mutableStateOf(initialCode ?: vm.shipments.firstOrNull()?.trackingCode ?: "RFQ-84920")
    }
    var activeShipment by remember(initialCode, vm.shipments.size) {
        mutableStateOf<Shipment?>(
            vm.shipments.find { it.trackingCode.equals(searchCode, ignoreCase = true) }
                ?: vm.shipments.firstOrNull()
        )
    }
    var otpInput by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }

    // Keep synced when shipment state changes (e.g., confirmed)
    val liveShipment = activeShipment?.let { cur ->
        vm.shipments.find { it.trackingCode == cur.trackingCode } ?: cur
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { RafeeqTopHeader(notificationCount = 3) }

        // Pill Search Bar (Stitch _4/screen.png)
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("رقم تتبع الشحنة", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                TextField(
                    value = searchCode,
                    onValueChange = { searchCode = it },
                    singleLine = true,
                    placeholder = { Text("مثال: RFQ-84920") },
                    trailingIcon = {
                        IconButton(onClick = {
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

        if (liveShipment != null) {
            // Shipment Summary Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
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
                                Text("الشركة", fontSize = 11.sp, color = TextMuted)
                                Text(liveShipment.companyName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("الوزن المحتسب", fontSize = 11.sp, color = TextMuted)
                                Text("${liveShipment.chargeableWeightKg} كجم", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("المحجوز", fontSize = 11.sp, color = TextMuted)
                                Text("${liveShipment.totalAmount} ر.س", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = EmeraldPrimary)
                            }
                        }
                    }
                }
            }

            // Timeline Card ("مسار الشحنة")
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("مسار الشحنة", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        liveShipment.timeline.forEach { ev ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 5.dp)
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(if (ev.isCurrent) TerracottaDeep else EmeraldPrimary)
                                )
                                Column {
                                    Text(ev.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    Text(ev.subtitle, fontSize = 12.sp, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // Delivery Courier Card (Stitch _4/screen.png)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = liveShipment.courierName.take(1),
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text(liveShipment.courierName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(liveShipment.courierOffice, fontSize = 12.sp, color = TextSecondary)
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = PillInputBg,
                            modifier = Modifier
                                .size(42.dp)
                                .clickable {
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${liveShipment.courierPhone}"))
                                    context.startActivity(intent)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Call, contentDescription = "اتصال", tint = EmeraldPrimary)
                            }
                        }
                    }
                }
            }

            // OTP Delivery Confirmation Card ("تأكيد وصول البضاعة")
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = CardWhite,
                    border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("تأكيد وصول البضاعة", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                        if (liveShipment.deliveryConfirmed) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(EmeraldSoft)
                                    .padding(12.dp)
                            ) {
                                Icon(Icons.Outlined.Verified, contentDescription = null, tint = EmeraldDarkText)
                                Text(
                                    text = "تم تأكيد الاستلام النهائي وتحرير المستحقات لشركة الشحن بنجاح.",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDarkText
                                )
                            }
                        } else {
                            Text(
                                text = "أدخل رمز الاستلام (OTP) لتحرير مستحقات شركة الشحن (رمز التجربة: ${liveShipment.deliveryPin}).",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )

                            // 4-Box Apple-style OTP display + input
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                repeat(4) { i ->
                                    val ch = otpInput.getOrNull(i)?.toString() ?: "•"
                                    Surface(
                                        modifier = Modifier.weight(1f).height(56.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        color = PillInputBg
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = ch,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = TextPrimary,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = { if (it.length <= 4) otpInput = it.filter { c -> c.isDigit() } },
                                placeholder = { Text("أدخل الرمز المكون من 4 أرقام") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    if (vm.confirmDelivery(liveShipment.trackingCode, otpInput)) {
                                        otpInput = ""
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier.fillMaxWidth().height(52.dp)
                            ) {
                                Icon(Icons.Outlined.Verified, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("تأكيد استلام البضاعة", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
