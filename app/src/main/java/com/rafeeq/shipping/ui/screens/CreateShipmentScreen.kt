package com.rafeeq.shipping.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafeeq.shipping.data.RafeeqViewModel
import com.rafeeq.shipping.model.*
import com.rafeeq.shipping.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun CreateShipmentScreen(
    vm: RafeeqViewModel,
    onShipmentCreated: (String) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var direction by remember { mutableStateOf(ShippingDirection.SA_TO_YE) }
    var originCity by remember { mutableStateOf("الرياض") }
    var destinationCity by remember { mutableStateOf("صنعاء") }
    var category by remember { mutableStateOf(RafeeqCatalog.categories.first()) }
    var weightText by remember { mutableStateOf("12") }
    var lengthText by remember { mutableStateOf("40") }
    var widthText by remember { mutableStateOf("30") }
    var heightText by remember { mutableStateOf("25") }
    var declaredValueText by remember { mutableStateOf("500") }
    var fragile by remember { mutableStateOf(false) }
    var insured by remember { mutableStateOf(false) }
    var scopeFilter by remember { mutableStateOf<ServiceScope?>(null) }
    var receiverName by remember { mutableStateOf("عبدالله القحطاني") }
    var receiverPhone by remember { mutableStateOf("774128903") }
    var selectedCompanyId by remember { mutableStateOf<String?>(null) }
    var paymentMethod by remember { mutableStateOf(RafeeqCatalog.paymentMethods.first()) }

    val weightKg = weightText.toDoubleOrNull()?.coerceAtLeast(0.5) ?: 1.0
    val lengthCm = lengthText.toIntOrNull()?.coerceAtLeast(1) ?: 30
    val widthCm = widthText.toIntOrNull()?.coerceAtLeast(1) ?: 25
    val heightCm = heightText.toIntOrNull()?.coerceAtLeast(1) ?: 20
    val declaredValue = declaredValueText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val matchingCompanies = vm.companies.filter {
        RafeeqCatalog.matchesCompany(
            company = it,
            direction = direction,
            originCity = originCity,
            destinationCity = destinationCity,
            category = category,
            weightKg = weightKg,
            lengthCm = lengthCm,
            widthCm = widthCm,
            heightCm = heightCm,
            fragile = fragile,
            scopeFilter = scopeFilter
        )
    }

    val activeCompany = matchingCompanies.find { it.id == selectedCompanyId } ?: matchingCompanies.firstOrNull()
    val quote = activeCompany?.let {
        RafeeqCatalog.calculateQuote(
            company = it,
            weightKg = weightKg,
            lengthCm = lengthCm,
            widthCm = widthCm,
            heightCm = heightCm,
            category = category,
            fragile = fragile,
            insured = insured,
            declaredValue = declaredValue,
            commissionRatePercent = vm.commissionRatePercent,
            minCommission = vm.minCommission
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { RafeeqTopHeader(notificationCount = 3) }

        // Apple-style 3-Step Segmented Pill Bar (Stitch _3/screen.png)
        item {
            val steps = listOf(1 to "1. المسار", 2 to "2. الشركة", 3 to "3. الدفع")
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = CircleShape,
                color = PillInputBg
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    steps.forEach { (num, label) ->
                        val active = step == num
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) EmeraldPrimary else Color.Transparent)
                                .clickable { step = num }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Large Apple HIG Title
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = when (step) {
                        1 -> "تفاصيل الشحنة"
                        2 -> "الشركات المطابقة"
                        else -> "الدفع والعمولة"
                    },
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
                Text(
                    text = when (step) {
                        1 -> "حدد مسار الشحن والأبعاد وبيانات المستلم في خطوة واحدة."
                        2 -> "تظهر فقط شركات الشحن المطابقة لمسارك ونوع البضاعة والوزن."
                        else -> "راجع تفاصيل الفاتورة العالمية وعمولة رفيق وأكّد الشحنة."
                    },
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }
        }

        if (step == 1) {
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
                        // Direction Toggle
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
                                            selectedCompanyId = null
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

                        // Origin & Destination Pickers
                        val origins = if (direction == ShippingDirection.SA_TO_YE) RafeeqCatalog.saudiCities else RafeeqCatalog.yemenCities
                        val dests = if (direction == ShippingDirection.SA_TO_YE) RafeeqCatalog.yemenCities else RafeeqCatalog.saudiCities

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PillDropdown(
                                label = if (direction == ShippingDirection.SA_TO_YE) "من (السعودية)" else "من (اليمن)",
                                value = originCity,
                                options = origins,
                                onSelect = { originCity = it; selectedCompanyId = null },
                                modifier = Modifier.weight(1f)
                            )
                            PillDropdown(
                                label = if (direction == ShippingDirection.SA_TO_YE) "إلى (اليمن)" else "إلى (السعودية)",
                                value = destinationCity,
                                options = dests,
                                onSelect = { destinationCity = it; selectedCompanyId = null },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Category & Weight
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PillDropdown(
                                label = "نوع البضاعة",
                                value = category,
                                options = RafeeqCatalog.categories,
                                onSelect = { category = it; selectedCompanyId = null },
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

                        // International Dimensions (L x W x H cm)
                        Text(
                            text = "الأبعاد بالسنتيمتر (لحساب الوزن الحجمي العالمي)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillTextField("الطول", lengthText, { lengthText = it }, true, Modifier.weight(1f))
                            PillTextField("العرض", widthText, { widthText = it }, true, Modifier.weight(1f))
                            PillTextField("الارتفاع", heightText, { heightText = it }, true, Modifier.weight(1f))
                        }

                        // Fragile Switch
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(WarningBg.copy(alpha = 0.5f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "شحنة قابلة للكسر / عناية خاصة",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarningText
                            )
                            Switch(
                                checked = fragile,
                                onCheckedChange = { fragile = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                            )
                        }

                        // Receiver Info
                        PillTextField(
                            label = "اسم المستلم",
                            value = receiverName,
                            onValueChange = { receiverName = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                        PillTextField(
                            label = "جوال المستلم",
                            value = receiverPhone,
                            onValueChange = { receiverPhone = it },
                            isNumeric = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = { step = 2 },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(54.dp)
                ) {
                    Text(
                        text = "التالي: اختيار شركة الشحن (${matchingCompanies.size} مطابقة)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }

        if (step == 2) {
            // Optional Scope Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = scopeFilter == null,
                        onClick = { scopeFilter = null },
                        label = { Text("جميع النطاقات", fontSize = 12.sp) }
                    )
                    ServiceScope.entries.forEach { sc ->
                        FilterChip(
                            selected = scopeFilter == sc,
                            onClick = { scopeFilter = sc },
                            label = { Text(sc.short, fontSize = 12.sp) }
                        )
                    }
                }
            }

            if (matchingCompanies.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = ErrorSoft,
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "لا توجد شركة شحن مطابقة لهذه المواصفات",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = ErrorRed
                            )
                            Text(
                                text = "المسار: $originCity ⟵ $destinationCity • النوع: $category • الوزن: $weightKg كجم. جرّب تغيير المسار أو إزالة تصفية النطاق.",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                matchingCompanies.forEach { company ->
                    item(key = company.id) {
                        val cQuote = RafeeqCatalog.calculateQuote(
                            company, weightKg, lengthCm, widthCm, heightCm, category,
                            fragile, false, declaredValue, vm.commissionRatePercent, vm.minCommission
                        )
                        val selected = activeCompany?.id == company.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable { selectedCompanyId = company.id },
                            shape = RoundedCornerShape(22.dp),
                            color = if (selected) EmeraldSoft.copy(alpha = 0.45f) else CardWhite,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) EmeraldPrimary else HairlineBorder)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(company.name, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                                        Text(
                                            "${company.serviceScope.label} • ${company.estimatedDays}",
                                            fontSize = 12.sp,
                                            color = TextSecondary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "${cQuote.shippingFee.roundToInt()} ر.س",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = EmeraldPrimary
                                        )
                                        Text(
                                            "وزن محتسب ${cQuote.chargeableWeightKg} كجم",
                                            fontSize = 11.sp,
                                            color = TextMuted
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SmallTag("معامل حجمي ÷${company.volumetricDivisor}")
                                    SmallTag("نوع ×${cQuote.categoryMultiplier}")
                                    SmallTag("وقود ${company.fuelSurchargePercent.roundToInt()}%")
                                }
                            }
                        }
                    }
                }

                // Optional Cargo Insurance
                if (activeCompany?.supportsInsurance == true) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = EmeraldPrimary)
                                    Column {
                                        Text("تأمين البضاعة الاختياري (2%)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text("تغطية بقيمة $declaredValueText ر.س", fontSize = 11.sp, color = TextSecondary)
                                    }
                                }
                                Switch(
                                    checked = insured,
                                    onCheckedChange = { insured = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                                )
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = { step = 3 },
                        enabled = activeCompany != null,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(54.dp)
                    ) {
                        Text("التالي: مراجعة الفاتورة والدفع", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (step == 3 && activeCompany != null && quote != null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("اختر وسيلة الدفع", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        RafeeqCatalog.paymentMethods.forEach { method ->
                            val selected = paymentMethod == method
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { paymentMethod = method },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) EmeraldSoft else PillInputBg,
                                border = if (selected) BorderStroke(1.5.dp, EmeraldPrimary) else null
                            ) {
                                Text(
                                    text = method,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) EmeraldDarkText else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Itemized International Invoice Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = EmeraldPrimary
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ملخص الفاتورة (التسعير العالمي)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD1FAE5))
                        InvoiceRow("الوزن المحتسب (${if (quote.pricedByVolumetric) "حجمي" else "فعلي"})", "${quote.chargeableWeightKg} كجم")
                        InvoiceRow("أجرة الوزن × معامل النوع (${quote.categoryMultiplier})", "${quote.baseAndWeightFee.roundToInt()} ر.س")
                        InvoiceRow("رسوم الوقود والعبور", "${quote.fuelSurcharge.roundToInt()} ر.س")
                        if (quote.fragileSurcharge > 0) InvoiceRow("رسوم القابل للكسر", "${quote.fragileSurcharge.roundToInt()} ر.س")
                        if (quote.insuranceFee > 0) InvoiceRow("تأمين البضاعة (2%)", "${quote.insuranceFee.roundToInt()} ر.س")
                        InvoiceRow("عمولة منصة رفيق (${vm.commissionRatePercent}%)", "${quote.appCommission.roundToInt()} ر.س")
                        HorizontalDivider(color = Color.White.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("الإجمالي المستحق", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Text("${quote.totalAmount.roundToInt()} ر.س", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFEF3C7))
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        val created = vm.createShipment(
                            direction = direction,
                            originCity = originCity,
                            destinationCity = destinationCity,
                            company = activeCompany,
                            category = category,
                            weightKg = weightKg,
                            lengthCm = lengthCm,
                            widthCm = widthCm,
                            heightCm = heightCm,
                            fragile = fragile,
                            insured = insured,
                            declaredValue = declaredValue,
                            receiverName = receiverName,
                            receiverPhone = receiverPhone,
                            paymentMethod = paymentMethod
                        )
                        onShipmentCreated(created.trackingCode)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(56.dp)
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("تأكيد وإصدار البوليصة الآن", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun SmallTag(text: String) {
    Surface(shape = RoundedCornerShape(8.dp), color = PillInputBg) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun InvoiceRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.sp, color = Color(0xFFE2E8F0))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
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
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true },
                shape = RoundedCornerShape(16.dp),
                color = PillInputBg
            ) {
                Text(
                    text = value,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(opt) },
                        onClick = {
                            onSelect(opt)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
