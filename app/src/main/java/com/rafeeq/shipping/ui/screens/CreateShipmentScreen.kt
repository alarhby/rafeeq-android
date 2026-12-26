package com.rafeeq.shipping.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafeeq.shipping.data.RafeeqViewModel
import com.rafeeq.shipping.model.*
import com.rafeeq.shipping.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

@Composable
fun CreateShipmentScreen(
    vm: RafeeqViewModel,
    onShipmentCreated: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var direction by remember { mutableStateOf(ShippingDirection.SA_TO_YE) }
    var originCity by remember { mutableStateOf("الرياض") }
    var destinationCity by remember { mutableStateOf("صنعاء") }
    var category by remember { mutableStateOf(RafeeqCatalog.categories.first()) }
    var weightText by remember { mutableStateOf("5") }
    var lengthText by remember { mutableStateOf("40") }
    var widthText by remember { mutableStateOf("30") }
    var heightText by remember { mutableStateOf("25") }
    var declaredValueText by remember { mutableStateOf("500") }
    var fragile by remember { mutableStateOf(false) }

    var senderName by remember { mutableStateOf("") }
    var senderPhone by remember { mutableStateOf(vm.userPhone) }
    var pickupAddress by remember { mutableStateOf("الرياض") }
    var pickupLat by remember { mutableDoubleStateOf(24.7136) }
    var pickupLng by remember { mutableDoubleStateOf(46.6753) }
    var locationPinned by remember { mutableStateOf(false) }

    var receiverName by remember { mutableStateOf("") }
    var receiverPhone by remember { mutableStateOf("") }
    var receiverAddress by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var photoDataUrls by remember { mutableStateOf<List<String>>(emptyList()) }
    var photoBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var formError by remember { mutableStateOf<String?>(null) }
    var createdWaybill by remember { mutableStateOf<Shipment?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val encoded = mutableListOf<String>()
            val bitmaps = mutableListOf<Bitmap>()
            withContext(Dispatchers.IO) {
                uris.take(3).forEach { uri ->
                    try {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val raw = BitmapFactory.decodeStream(stream)
                            if (raw != null) {
                                val maxDim = 640f
                                val scale = minOf(1f, maxDim / max(raw.width, raw.height).toFloat())
                                val scaled = Bitmap.createScaledBitmap(
                                    raw,
                                    max(1, (raw.width * scale).toInt()),
                                    max(1, (raw.height * scale).toInt()),
                                    true
                                )
                                val baos = ByteArrayOutputStream()
                                scaled.compress(Bitmap.CompressFormat.JPEG, 60, baos)
                                val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                                encoded.add("data:image/jpeg;base64,$b64")
                                bitmaps.add(scaled)
                            }
                        }
                    } catch (_: Exception) {
                        // skip unreadable image
                    }
                }
            }
            if (encoded.isNotEmpty()) {
                photoDataUrls = (photoDataUrls + encoded).take(3)
                photoBitmaps = (photoBitmaps + bitmaps).take(3)
                formError = null
            }
        }
    }

    val weightKg = weightText.toDoubleOrNull()?.coerceAtLeast(0.5) ?: 1.0
    val lengthCm = lengthText.toIntOrNull()?.coerceAtLeast(1) ?: 30
    val widthCm = widthText.toIntOrNull()?.coerceAtLeast(1) ?: 25
    val heightCm = heightText.toIntOrNull()?.coerceAtLeast(1) ?: 20
    val declaredValue = declaredValueText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val senderCountry = if (direction == ShippingDirection.SA_TO_YE) "SA" else "YE"
    val receiverCountry = if (direction == ShippingDirection.SA_TO_YE) "YE" else "SA"

    // Printable / Shareable Waybill Dialog immediately after creation
    if (createdWaybill != null) {
        val wb = createdWaybill!!
        val mapUrl = "https://www.google.com/maps?q=${wb.pickupLat},${wb.pickupLng}"
        val waybillText = buildString {
            appendLine("📦 بوليصة شحن رفيق الإلكترونية")
            appendLine("رقم التتبع: ${wb.trackingCode}")
            appendLine("المسار: ${wb.originCity} ⟵ ${wb.destinationCity}")
            appendLine("المرسل: ${wb.senderName} (${wb.senderPhone})")
            appendLine("موقع الاستلام: ${wb.pickupAddress}")
            appendLine("رابط الخارطة: $mapUrl")
            appendLine("المستلم: ${wb.receiverName} (${wb.receiverPhone})")
            appendLine("البضاعة: ${wb.category} • الوزن: ${wb.actualWeightKg} كجم")
            appendLine("الحالة: ${wb.status.label}")
            appendLine("تتبع الشحنة: ${RafeeqCatalog.BASE_URL}")
        }

        AlertDialog(
            onDismissRequest = {
                val code = wb.trackingCode
                createdWaybill = null
                onShipmentCreated(code)
            },
            title = {
                Text("بوليصة الشحن الإلكترونية", fontWeight = FontWeight.ExtraBold, color = EmeraldPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(14.dp), color = EmeraldSoft) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Text("رقم التتبع: ${wb.trackingCode}", fontWeight = FontWeight.ExtraBold, color = EmeraldDarkText, fontSize = 15.sp)
                            Text("تم إرسال طلبك لشركات الشحن لتقديم التسعيرات ومواعيد الإيصال.", fontSize = 12.sp, color = EmeraldDarkText)
                        }
                    }
                    Text("المسار: ${wb.originCity} ⟵ ${wb.destinationCity}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("المرسل: ${wb.senderName} • ${wb.senderPhone}", fontSize = 12.sp, color = TextSecondary)
                    Text("المستلم: ${wb.receiverName} • ${wb.receiverPhone}", fontSize = 12.sp, color = TextSecondary)
                    Text("موقع الاستلام: ${wb.pickupAddress}", fontSize = 12.sp, color = TextSecondary)
                    Text("الصور المرفقة: ${wb.shipmentPhotos.size} صورة", fontSize = 12.sp, color = TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "بوليصة شحن رفيق ${wb.trackingCode}")
                            putExtra(Intent.EXTRA_TEXT, waybillText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "طباعة أو مشاركة البوليصة"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("طباعة / مشاركة")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    val code = wb.trackingCode
                    createdWaybill = null
                    onShipmentCreated(code)
                }) {
                    Text("متابعة التسعيرات")
                }
            }
        )
    }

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
                Text("تسجيل طلب شحن جديد", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                Text(
                    "سجّل بيانات شحنتك وموقع الاستلام وصور الطرد، وستصلك تسعيرات شركات الشحن مع تاريخ الإيصال المتوقع لتختار الأنسب.",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        if (formError != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = ErrorSoft,
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = formError!!,
                        color = ErrorRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Route & Cargo Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShippingDirection.entries.forEach { dir ->
                            val selected = direction == dir
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        direction = dir
                                        if (dir == ShippingDirection.SA_TO_YE) {
                                            originCity = "الرياض"
                                            destinationCity = "صنعاء"
                                        } else {
                                            originCity = "صنعاء"
                                            destinationCity = "الرياض"
                                        }
                                        val coords = RafeeqCatalog.cityCoords[originCity] ?: (24.7136 to 46.6753)
                                        pickupLat = coords.first
                                        pickupLng = coords.second
                                        pickupAddress = originCity
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) EmeraldSoft else PillInputBg,
                                border = if (selected) BorderStroke(1.5.dp, EmeraldPrimary) else null
                            ) {
                                Text(
                                    text = dir.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) EmeraldDarkText else TextSecondary,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                )
                            }
                        }
                    }

                    val origins = if (direction == ShippingDirection.SA_TO_YE) RafeeqCatalog.saudiCities else RafeeqCatalog.yemenCities
                    val dests = if (direction == ShippingDirection.SA_TO_YE) RafeeqCatalog.yemenCities else RafeeqCatalog.saudiCities

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillDropdown(
                            label = if (direction == ShippingDirection.SA_TO_YE) "من (السعودية)" else "من (اليمن)",
                            value = originCity,
                            options = origins,
                            onSelect = {
                                originCity = it
                                val coords = RafeeqCatalog.cityCoords[it] ?: (24.7136 to 46.6753)
                                pickupLat = coords.first
                                pickupLng = coords.second
                                pickupAddress = it
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PillDropdown(
                            label = if (direction == ShippingDirection.SA_TO_YE) "إلى (اليمن)" else "إلى (السعودية)",
                            value = destinationCity,
                            options = dests,
                            onSelect = { destinationCity = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillDropdown(
                            label = "نوع البضاعة",
                            value = category,
                            options = RafeeqCatalog.categories,
                            onSelect = { category = it },
                            modifier = Modifier.weight(1.3f)
                        )
                        PillTextField(
                            label = "الوزن (كجم)",
                            value = weightText,
                            onValueChange = { weightText = it },
                            isNumeric = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    Text("الأبعاد بالسنتيمتر (للوزن الحجمي)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillTextField("الطول", lengthText, { lengthText = it }, true, Modifier.weight(1f))
                        PillTextField("العرض", widthText, { widthText = it }, true, Modifier.weight(1f))
                        PillTextField("الارتفاع", heightText, { heightText = it }, true, Modifier.weight(1f))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(WarningBg.copy(alpha = 0.5f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("شحنة قابلة للكسر / عناية خاصة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WarningText)
                        Switch(
                            checked = fragile,
                            onCheckedChange = { fragile = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                        )
                    }
                }
            }
        }

        // Sender & Receiver Validated Phones Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("بيانات المرسل والمستلم (تحقق إلزامي للجوال)", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillTextField("اسم المرسل", senderName, { senderName = it }, false, Modifier.weight(1f))
                        PillTextField(
                            label = if (senderCountry == "SA") "جوال المرسل (05...)" else "جوال المرسل (77...)",
                            value = senderPhone,
                            onValueChange = { senderPhone = it },
                            isNumeric = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillTextField("اسم المستلم", receiverName, { receiverName = it }, false, Modifier.weight(1f))
                        PillTextField(
                            label = if (receiverCountry == "YE") "جوال المستلم (77...)" else "جوال المستلم (05...)",
                            value = receiverPhone,
                            onValueChange = { receiverPhone = it },
                            isNumeric = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PillTextField("عنوان المستلم التفصيلي", receiverAddress, { receiverAddress = it }, false, Modifier.fillMaxWidth())
                }
            }
        }

        // Pickup Location on Map (Required)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                border = BorderStroke(if (locationPinned) 1.5.dp else 1.dp, if (locationPinned) EmeraldPrimary else HairlineBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = EmeraldPrimary)
                        Text("تحديد موقع استلام الشحنة على الخارطة (إلزامي)", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                    }
                    PillTextField("العنوان / الحي / أقرب معلم للاستلام", pickupAddress, { pickupAddress = it }, false, Modifier.fillMaxWidth())
                    Text(
                        text = "الإحداثيات: ${"%.4f".format(pickupLat)}, ${"%.4f".format(pickupLng)}",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val coords = RafeeqCatalog.cityCoords[originCity] ?: (24.7136 to 46.6753)
                                pickupLat = coords.first
                                pickupLng = coords.second
                                locationPinned = true
                                formError = null
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = if (locationPinned) EmeraldSoft else EmeraldPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Outlined.MyLocation,
                                contentDescription = null,
                                tint = if (locationPinned) EmeraldDarkText else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (locationPinned) "تم تثبيت الموقع ✓" else "تثبيت موقع الاستلام",
                                color = if (locationPinned) EmeraldDarkText else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val uri = Uri.parse("geo:$pickupLat,$pickupLng?q=$pickupLat,$pickupLng(${Uri.encode(pickupAddress)})")
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                locationPinned = true
                            },
                            shape = CircleShape
                        ) {
                            Text("فتح الخارطة", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Mandatory 1 to 3 Shipment Photos
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("صور الشحنة (1 إلى 3 صور إلزامي)", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                        Surface(shape = CircleShape, color = if (photoDataUrls.isNotEmpty()) EmeraldSoft else WarningBg) {
                            Text(
                                text = "${photoDataUrls.size} / 3",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (photoDataUrls.isNotEmpty()) EmeraldDarkText else WarningText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (photoBitmaps.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            photoBitmaps.forEachIndexed { idx, bmp ->
                                Box(modifier = Modifier.size(84.dp)) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "صورة الشحنة ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = ErrorRed,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(22.dp)
                                            .clickable {
                                                photoDataUrls = photoDataUrls.filterIndexed { i, _ -> i != idx }
                                                photoBitmaps = photoBitmaps.filterIndexed { i, _ -> i != idx }
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Close, contentDescription = "حذف", tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = photoDataUrls.size < 3,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("اختيار صور الشحنة (${3 - photoDataUrls.size} متبقية)", fontWeight = FontWeight.Bold)
                    }

                    PillTextField("ملاحظات إضافية لشركات الشحن (اختياري)", notes, { notes = it }, false, Modifier.fillMaxWidth())
                }
            }
        }

        // Submit Request Button
        item {
            Button(
                onClick = {
                    val (senderOk, senderNormOrErr) = RafeeqCatalog.validateMobilePhone(senderPhone, senderCountry)
                    val (recOk, recNormOrErr) = RafeeqCatalog.validateMobilePhone(receiverPhone, receiverCountry)
                    when {
                        senderName.trim().length < 2 -> formError = "يرجى إدخال اسم المرسل بشكل صحيح."
                        !senderOk -> formError = "جوال المرسل: $senderNormOrErr"
                        receiverName.trim().length < 2 -> formError = "يرجى إدخال اسم المستلم بشكل صحيح."
                        !recOk -> formError = "جوال المستلم: $recNormOrErr"
                        !locationPinned || pickupAddress.trim().length < 2 -> formError = "يرجى تثبيت موقع استلام الشحنة على الخارطة قبل الإرسال."
                        photoDataUrls.isEmpty() -> formError = "يرجى إرفاق صورة واحدة على الأقل للشحنة (وحتى 3 صور)."
                        else -> {
                            formError = null
                            vm.createShipmentRequestRemote(
                                direction = direction,
                                originCity = originCity,
                                destinationCity = destinationCity,
                                category = category,
                                weightKg = weightKg,
                                lengthCm = lengthCm,
                                widthCm = widthCm,
                                heightCm = heightCm,
                                fragile = fragile,
                                declaredValue = declaredValue,
                                senderName = senderName,
                                senderPhone = senderNormOrErr,
                                pickupLat = pickupLat,
                                pickupLng = pickupLng,
                                pickupAddress = pickupAddress,
                                receiverName = receiverName,
                                receiverPhone = recNormOrErr,
                                receiverAddress = receiverAddress,
                                shipmentPhotos = photoDataUrls,
                                notes = notes,
                                onCreated = { shipment ->
                                    createdWaybill = shipment
                                }
                            )
                        }
                    }
                },
                enabled = !vm.isSubmitting,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaDeep),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(56.dp)
            ) {
                if (vm.isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Outlined.Send, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("إرسال طلب الشحن لشركات الشحن", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun PillTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isNumeric: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        TextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = if (isNumeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = PillInputBg,
                unfocusedContainerColor = PillInputBg,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PillDropdown(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        Box {
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { expanded = true },
                shape = RoundedCornerShape(16.dp),
                color = PillInputBg
            ) {
                Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { opt ->
                    DropdownMenuItem(text = { Text(opt) }, onClick = { onSelect(opt); expanded = false })
                }
            }
        }
    }
}
