package com.rafeeq.shipping.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafeeq.shipping.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random

class RafeeqViewModel : ViewModel() {
    var selectedRole by mutableStateOf("مرسل")
    var commissionRatePercent by mutableDoubleStateOf(7.0)
    var minCommission by mutableDoubleStateOf(15.0)
    var quickCalcWeight by mutableIntStateOf(15)
    var toastMessage by mutableStateOf<String?>(null)

    val banners = mutableStateListOf(
        BannerItem(
            id = "b1",
            title = "خصم 15% على شحنات التجار عبر الوديعة",
            subtitle = "رحلات يومية من الرياض وجدة إلى صنعاء وعدن",
            badge = "عرض التجار",
            drawableKey = "banner_1",
            isActive = true
        ),
        BannerItem(
            id = "b2",
            title = "تأمين شامل وضمان رفيق المالي",
            subtitle = "نحفظ مبلغ الشحنة بأمان حتى تأكيد استلام البضاعة برمز OTP",
            badge = "ضمان رفيق",
            drawableKey = "banner_2",
            isActive = true
        )
    )

    val companies = mutableStateListOf(
        ShippingCompany(
            id = "masar-express",
            name = "شركة المسار السريع",
            code = "MSR-YE",
            direction = CompanyDirection.BOTH,
            serviceScope = ServiceScope.DOOR_TO_DOOR,
            acceptedCategories = listOf(
                "إلكترونيات وأجهزة", "أغراض شخصية وهدايا", "عسل ومنتجات يمنية",
                "ملابس ومنسوجات", "مستندات وأوراق رسمية"
            ),
            originCities = listOf("الرياض", "جدة", "الدمام", "مكة المكرمة", "خميس مشيط", "صنعاء", "عدن", "المكلا"),
            destinationCities = listOf("صنعاء", "عدن", "المكلا", "تعز", "إب", "الرياض", "جدة", "الدمام"),
            maxWeightKg = 500.0,
            supportsFragile = true,
            supportsInsurance = true,
            baseFee = 45.0,
            pricePerKg = 12.0,
            minShippingFee = 65.0,
            volumetricDivisor = 5000,
            fuelSurchargePercent = 8.0,
            fragileFee = 25.0,
            categoryMultipliers = mapOf(
                "إلكترونيات وأجهزة" to 1.25,
                "عسل ومنتجات يمنية" to 1.15,
                "مستندات وأوراق رسمية" to 1.2,
                "أغراض شخصية وهدايا" to 1.0,
                "ملابس ومنسوجات" to 1.0
            ),
            estimatedDays = "2 - 3 أيام عمل",
            rating = 4.9,
            phone = "+966 55 123 4501",
            borderCrossing = "منفذ الوديعة البري"
        ),
        ShippingCompany(
            id = "yamamah-intl",
            name = "اليمامة للنقل الدولي",
            code = "YMM-LOG",
            direction = CompanyDirection.BOTH,
            serviceScope = ServiceScope.BRANCH_TO_BRANCH,
            acceptedCategories = listOf(
                "قطع غيار سيارات", "معدات وأدوات تجارية", "عسل ومنتجات يمنية",
                "شحن مبرد ومواد غذائية", "أغراض شخصية وهدايا", "ملابس ومنسوجات"
            ),
            originCities = listOf("الرياض", "جدة", "الدمام", "نجران", "جازان", "أبها", "صنعاء", "عدن", "مأرب"),
            destinationCities = listOf("صنعاء", "عدن", "تعز", "مأرب", "سيئون", "المكلا", "الرياض", "جدة", "الدمام"),
            maxWeightKg = 5000.0,
            supportsFragile = true,
            supportsInsurance = true,
            baseFee = 55.0,
            pricePerKg = 10.0,
            minShippingFee = 80.0,
            volumetricDivisor = 4000,
            fuelSurchargePercent = 10.0,
            fragileFee = 30.0,
            categoryMultipliers = mapOf(
                "قطع غيار سيارات" to 1.15,
                "معدات وأدوات تجارية" to 1.2,
                "شحن مبرد ومواد غذائية" to 1.35,
                "عسل ومنتجات يمنية" to 1.1
            ),
            estimatedDays = "3 - 4 أيام عمل",
            rating = 4.8,
            phone = "+966 54 778 9022",
            borderCrossing = "منفذ الوديعة / الطوال"
        ),
        ShippingCompany(
            id = "qawafil-jazirah",
            name = "قوافل الجزيرة للشحن",
            code = "QWF-VIP",
            direction = CompanyDirection.YE_TO_SA,
            serviceScope = ServiceScope.DOOR_TO_DOOR,
            acceptedCategories = listOf(
                "مستندات وأوراق رسمية", "عسل ومنتجات يمنية", "إلكترونيات وأجهزة", "أغراض شخصية وهدايا"
            ),
            originCities = listOf("صنعاء", "عدن", "تعز", "المكلا", "سيئون", "إب"),
            destinationCities = listOf("الرياض", "جدة", "الدمام", "مكة المكرمة", "المدينة المنورة", "أبها", "الطائف"),
            maxWeightKg = 80.0,
            supportsFragile = true,
            supportsInsurance = true,
            baseFee = 75.0,
            pricePerKg = 18.0,
            minShippingFee = 95.0,
            volumetricDivisor = 6000,
            fuelSurchargePercent = 12.0,
            fragileFee = 35.0,
            categoryMultipliers = mapOf(
                "مستندات وأوراق رسمية" to 1.3,
                "إلكترونيات وأجهزة" to 1.3,
                "عسل ومنتجات يمنية" to 1.15
            ),
            estimatedDays = "1 - 2 يوم عمل",
            rating = 4.9,
            phone = "+966 50 991 3344",
            borderCrossing = "الشحن السريع / الوديعة VIP"
        )
    )

    val shipments = mutableStateListOf(
        Shipment(
            id = "s1",
            trackingCode = "RFQ-84920",
            direction = ShippingDirection.SA_TO_YE,
            originCity = "الرياض",
            destinationCity = "صنعاء",
            companyName = "شركة المسار السريع",
            serviceScope = ServiceScope.DOOR_TO_DOOR,
            category = "إلكترونيات وأجهزة",
            actualWeightKg = 12.0,
            volumetricWeightKg = 9.6,
            chargeableWeightKg = 12.0,
            lengthCm = 40,
            widthCm = 40,
            heightCm = 30,
            shippingFee = 180.0,
            insuranceFee = 0.0,
            appCommission = 12.6,
            totalAmount = 192.6,
            status = ShipmentStatus.ARRIVED,
            paymentMethod = "بطاقة مدى / فيزا (ضمان رفيق)",
            deliveryPin = "9284",
            deliveryConfirmed = false,
            receiverName = "عبدالله القحطاني",
            receiverPhone = "774128903",
            courierName = "سالم باوزير",
            courierOffice = "مندوب تسليم صنعاء - شارع الستين",
            courierPhone = "+967774128903",
            timeline = listOf(
                TimelineEvent("وصلت إلى مكتب التسليم في صنعاء", "اليوم، 10:30 ص • بانتظار التأكيد", isCurrent = true),
                TimelineEvent("إتمام التخليص في منفذ الوديعة", "24 ديسمبر، 04:15 م"),
                TimelineEvent("انطلقت من مستودع الرياض", "22 ديسمبر، 08:00 ص")
            )
        ),
        Shipment(
            id = "s2",
            trackingCode = "RFQ-84815",
            direction = ShippingDirection.SA_TO_YE,
            originCity = "جدة",
            destinationCity = "عدن",
            companyName = "اليمامة للنقل الدولي",
            serviceScope = ServiceScope.BRANCH_TO_BRANCH,
            category = "أغراض شخصية وهدايا",
            actualWeightKg = 8.0,
            volumetricWeightKg = 6.0,
            chargeableWeightKg = 8.0,
            lengthCm = 40,
            widthCm = 30,
            heightCm = 20,
            shippingFee = 148.0,
            insuranceFee = 0.0,
            appCommission = 15.0,
            totalAmount = 163.0,
            status = ShipmentStatus.CUSTOMS,
            paymentMethod = "تحويل بنكي سعودي (الراجحي / الأهلي)",
            deliveryPin = "4510",
            deliveryConfirmed = false,
            receiverName = "محمد باحكيم",
            receiverPhone = "771223344",
            courierName = "عمر العطاس",
            courierOffice = "فرع عدن - المنصورة",
            courierPhone = "+967771223344",
            timeline = listOf(
                TimelineEvent("في إجراءات التخليص بمنفذ الوديعة", "اليوم، 09:00 ص", isCurrent = true),
                TimelineEvent("تم الاستلام من المرسل في جدة", "23 ديسمبر، 02:30 م")
            )
        )
    )

    fun createShipment(
        direction: ShippingDirection,
        originCity: String,
        destinationCity: String,
        company: ShippingCompany,
        category: String,
        weightKg: Double,
        lengthCm: Int,
        widthCm: Int,
        heightCm: Int,
        fragile: Boolean,
        insured: Boolean,
        declaredValue: Double,
        receiverName: String,
        receiverPhone: String,
        paymentMethod: String
    ): Shipment {
        val quote = RafeeqCatalog.calculateQuote(
            company = company,
            weightKg = weightKg,
            lengthCm = lengthCm,
            widthCm = widthCm,
            heightCm = heightCm,
            category = category,
            fragile = fragile,
            insured = insured,
            declaredValue = declaredValue,
            commissionRatePercent = commissionRatePercent,
            minCommission = minCommission
        )
        val code = "RFQ-${Random.nextInt(10000, 99999)}"
        val pin = Random.nextInt(1000, 9999).toString()
        val item = Shipment(
            id = "s-${System.currentTimeMillis()}",
            trackingCode = code,
            direction = direction,
            originCity = originCity,
            destinationCity = destinationCity,
            companyName = company.name,
            serviceScope = company.serviceScope,
            category = category,
            actualWeightKg = quote.actualWeightKg,
            volumetricWeightKg = quote.volumetricWeightKg,
            chargeableWeightKg = quote.chargeableWeightKg,
            lengthCm = lengthCm,
            widthCm = widthCm,
            heightCm = heightCm,
            shippingFee = quote.shippingFee,
            insuranceFee = quote.insuranceFee,
            appCommission = quote.appCommission,
            totalAmount = quote.totalAmount,
            status = ShipmentStatus.PENDING,
            paymentMethod = paymentMethod,
            deliveryPin = pin,
            deliveryConfirmed = false,
            receiverName = receiverName.ifBlank { "مستلم الشحنة" },
            receiverPhone = receiverPhone.ifBlank { "770000000" },
            courierName = "مندوب ${company.name}",
            courierOffice = "مكتب تسليم $destinationCity",
            courierPhone = company.phone,
            timeline = listOf(
                TimelineEvent(
                    title = "تم تسجيل الشحنة عبر ${company.name}",
                    subtitle = "الآن • الوزن المحتسب ${quote.chargeableWeightKg} كجم",
                    isCurrent = true
                )
            )
        )
        shipments.add(0, item)
        toastMessage = "تم إصدار البوليصة $code (رمز التأكيد: $pin)"
        return item
    }

    fun confirmDelivery(trackingCode: String, enteredPin: String): Boolean {
        val idx = shipments.indexOfFirst { it.trackingCode.equals(trackingCode, ignoreCase = true) }
        if (idx == -1) return false
        val current = shipments[idx]
        if (current.deliveryPin != enteredPin.trim()) {
            toastMessage = "رمز التأكيد (OTP) غير صحيح — الرمز الصحيح هو ${current.deliveryPin}"
            return false
        }
        val updatedTimeline = listOf(
            TimelineEvent("تم تسليم البضاعة وتأكيد الوصول بنجاح", "الآن • تم تحرير المستحق للشركة", isCurrent = true)
        ) + current.timeline.map { it.copy(isCurrent = false) }
        shipments[idx] = current.copy(
            status = ShipmentStatus.DELIVERED,
            deliveryConfirmed = true,
            timeline = updatedTimeline
        )
        toastMessage = "تم توثيق وصول الشحنة $trackingCode وتحرير المبلغ لشركة الشحن"
        return true
    }

    fun lookupRemoteTracking(code: String, onResult: (Shipment?) -> Unit) {
        val local = shipments.find { it.trackingCode.equals(code.trim(), ignoreCase = true) }
        if (local != null) {
            onResult(local)
            return
        }
        viewModelScope.launch {
            val remote = withContext(Dispatchers.IO) {
                try {
                    val conn = URL("https://rafeeq-cargo.cloud.run/api/track/${code.trim().uppercase()}")
                        .openConnection() as HttpURLConnection
                    conn.connectTimeout = 5000
                    conn.readTimeout = 5000
                    if (conn.responseCode == 200) {
                        val body = conn.inputStream.bufferedReader().readText()
                        val json = JSONObject(body)
                        Shipment(
                            id = json.optString("id", code),
                            trackingCode = json.optString("trackingCode", code.uppercase()),
                            direction = if (json.optString("direction") == "ye_to_sa") ShippingDirection.YE_TO_SA else ShippingDirection.SA_TO_YE,
                            originCity = json.optString("originCity", "الرياض"),
                            destinationCity = json.optString("destinationCity", "صنعاء"),
                            companyName = json.optString("companyName", "شركة شحن رفيق"),
                            serviceScope = ServiceScope.DOOR_TO_DOOR,
                            category = json.optString("category", "بضاعة عامة"),
                            actualWeightKg = json.optDouble("weightKg", 5.0),
                            volumetricWeightKg = json.optDouble("weightKg", 5.0),
                            chargeableWeightKg = json.optDouble("chargeableWeightKg", json.optDouble("weightKg", 5.0)),
                            lengthCm = 30,
                            widthCm = 30,
                            heightCm = 20,
                            shippingFee = 0.0,
                            insuranceFee = 0.0,
                            appCommission = 0.0,
                            totalAmount = 0.0,
                            status = if (json.optBoolean("deliveryConfirmed")) ShipmentStatus.DELIVERED else ShipmentStatus.IN_TRANSIT,
                            paymentMethod = "مسجلة عبر المنصة السحابية",
                            deliveryPin = "****",
                            deliveryConfirmed = json.optBoolean("deliveryConfirmed"),
                            receiverName = "مستلم موثق",
                            receiverPhone = "",
                            courierName = "فريق توصيل رفيق",
                            courierOffice = json.optString("borderCrossing", "منفذ الوديعة"),
                            courierPhone = "+966500000000",
                            timeline = listOf(
                                TimelineEvent("متصلة مباشرة بمنصة رفيق السحابية", json.optString("status", "قيد الشحن"), isCurrent = true)
                            )
                        )
                    } else null
                } catch (_: Exception) {
                    null
                }
            }
            onResult(remote)
        }
    }

    fun toggleBanner(id: String) {
        val idx = banners.indexOfFirst { it.id == id }
        if (idx >= 0) banners[idx] = banners[idx].copy(isActive = !banners[idx].isActive)
    }

    fun addBanner(title: String, subtitle: String, badge: String) {
        if (title.isBlank()) return
        banners.add(
            0,
            BannerItem(
                id = "b-${System.currentTimeMillis()}",
                title = title.trim(),
                subtitle = subtitle.trim().ifBlank { "إعلان مضاف من لوحة التحكم" },
                badge = badge.trim().ifBlank { "جديد رفيق" },
                drawableKey = if (banners.size % 2 == 0) "banner_1" else "banner_2",
                isActive = true
            )
        )
        toastMessage = "تم نشر البنر الجديد في الشاشة الرئيسية"
    }

    fun toggleCompany(id: String) {
        val idx = companies.indexOfFirst { it.id == id }
        if (idx >= 0) companies[idx] = companies[idx].copy(isActive = !companies[idx].isActive)
    }

    fun addCompany(
        name: String,
        scope: ServiceScope,
        baseFee: Double,
        pricePerKg: Double,
        divisor: Int
    ) {
        if (name.isBlank()) return
        companies.add(
            0,
            ShippingCompany(
                id = "c-${System.currentTimeMillis()}",
                name = name.trim(),
                code = "RFQ-${Random.nextInt(100, 999)}",
                direction = CompanyDirection.BOTH,
                serviceScope = scope,
                acceptedCategories = RafeeqCatalog.categories,
                originCities = RafeeqCatalog.saudiCities + RafeeqCatalog.yemenCities,
                destinationCities = RafeeqCatalog.saudiCities + RafeeqCatalog.yemenCities,
                maxWeightKg = 1000.0,
                supportsFragile = true,
                supportsInsurance = true,
                baseFee = baseFee,
                pricePerKg = pricePerKg,
                minShippingFee = baseFee + 20.0,
                volumetricDivisor = divisor,
                fuelSurchargePercent = 8.0,
                fragileFee = 25.0,
                categoryMultipliers = mapOf("إلكترونيات وأجهزة" to 1.2, "عسل ومنتجات يمنية" to 1.15),
                estimatedDays = "2 - 4 أيام عمل",
                rating = 4.9,
                phone = "+966 55 000 1122",
                borderCrossing = "منفذ الوديعة البري",
                isActive = true
            )
        )
        toastMessage = "تمت إضافة شركة $name بنجاح"
    }
}
