package com.rafeeq.shipping.model

import kotlin.math.max
import kotlin.math.roundToInt

enum class ShippingDirection(val apiValue: String, val label: String) {
    SA_TO_YE("sa_to_ye", "السعودية ⟵ اليمن"),
    YE_TO_SA("ye_to_sa", "اليمن ⟵ السعودية");

    companion object {
        fun fromApi(v: String): ShippingDirection =
            if (v == "ye_to_sa") YE_TO_SA else SA_TO_YE
    }
}

enum class CompanyDirection(val label: String) {
    BOTH("الاتجاهين"),
    SA_TO_YE("السعودية ⟵ اليمن"),
    YE_TO_SA("اليمن ⟵ السعودية");

    companion object {
        fun fromApi(v: String): CompanyDirection = when (v) {
            "sa_to_ye" -> SA_TO_YE
            "ye_to_sa" -> YE_TO_SA
            else -> BOTH
        }
    }
}

enum class ServiceScope(val apiValue: String, val label: String, val short: String) {
    DOOR_TO_DOOR("door_to_door", "من الباب إلى الباب", "باب للباب"),
    BRANCH_TO_BRANCH("branch_to_branch", "من الفرع إلى الفرع", "فرع للفرع"),
    DOOR_TO_BRANCH("door_to_branch", "من الباب إلى الفرع", "باب للفرع"),
    BRANCH_TO_DOOR("branch_to_door", "من الفرع إلى الباب", "فرع للباب");

    companion object {
        fun fromApi(v: String): ServiceScope =
            entries.find { it.apiValue == v } ?: DOOR_TO_DOOR
    }
}

enum class ShipmentStatus(val apiValue: String, val label: String) {
    AWAITING_QUOTES("awaiting_quotes", "بانتظار تسعيرات الشركات"),
    QUOTE_ACCEPTED("quote_accepted", "تم اعتماد التسعيرة — بانتظار الدفع"),
    PAID_READY_FOR_PICKUP("paid_ready_for_pickup", "مدفوعة — جاهزة للاستلام"),
    PICKED_UP("picked_up", "تم الاستلام من المرسل"),
    IN_TRANSIT("in_transit", "في الطريق للمنفذ"),
    CUSTOMS("customs", "التخليص الجمركي"),
    OUT_FOR_DELIVERY("out_for_delivery", "جاري التوصيل للمستلم"),
    DELIVERED("delivered", "تم التسليم وإرفاق صور الإثبات"),
    CANCELLED("cancelled", "ملغاة");

    companion object {
        fun fromApi(v: String): ShipmentStatus =
            entries.find { it.apiValue == v } ?: AWAITING_QUOTES
    }
}

data class ShippingCompany(
    val id: String,
    val name: String,
    val code: String,
    val direction: CompanyDirection,
    val serviceScope: ServiceScope,
    val acceptedCategories: List<String>,
    val originCities: List<String>,
    val destinationCities: List<String>,
    val maxWeightKg: Double,
    val supportsFragile: Boolean,
    val supportsInsurance: Boolean,
    val baseFee: Double,
    val pricePerKg: Double,
    val minShippingFee: Double,
    val volumetricDivisor: Int,
    val fuelSurchargePercent: Double,
    val fragileFee: Double,
    val categoryMultipliers: Map<String, Double>,
    val estimatedDays: String,
    val rating: Double,
    val phone: String,
    val borderCrossing: String,
    val isActive: Boolean = true
)

data class BannerItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val imageUrl: String,
    val isActive: Boolean = true
)

data class TimelineEvent(
    val title: String,
    val subtitle: String,
    val isCurrent: Boolean = false
)

data class ShipmentQuote(
    val id: String,
    val shipmentId: String,
    val trackingCode: String,
    val companyId: String,
    val companyName: String,
    val companyPhone: String,
    val serviceScope: ServiceScope,
    val quotedPrice: Double,
    val appCommission: Double,
    val totalAmount: Double,
    val estimatedDeliveryDate: String,
    val notes: String,
    val status: String
)

data class AppNotification(
    val id: String,
    val trackingCode: String,
    val title: String,
    val message: String,
    val isRead: Boolean,
    val createdAt: String
)

data class Shipment(
    val id: String,
    val trackingCode: String,
    val direction: ShippingDirection,
    val originCity: String,
    val destinationCity: String,
    val borderCrossing: String,
    val companyName: String,
    val companyPhone: String,
    val serviceScope: ServiceScope,
    val category: String,
    val actualWeightKg: Double,
    val volumetricWeightKg: Double,
    val chargeableWeightKg: Double,
    val lengthCm: Int,
    val widthCm: Int,
    val heightCm: Int,
    val shippingFee: Double,
    val insuranceFee: Double,
    val appCommission: Double,
    val totalAmount: Double,
    val status: ShipmentStatus,
    val paymentStatus: String,
    val paymentMethod: String,
    val deliveryConfirmed: Boolean,
    val senderName: String,
    val senderPhone: String,
    val pickupLat: Double,
    val pickupLng: Double,
    val pickupAddress: String,
    val receiverName: String,
    val receiverPhone: String,
    val receiverAddress: String,
    val estimatedDeliveryDate: String,
    val shipmentPhotos: List<String>,
    val deliveryProofPhotos: List<String>,
    val timeline: List<TimelineEvent>
)

data class InternationalQuote(
    val actualWeightKg: Double,
    val volumetricWeightKg: Double,
    val chargeableWeightKg: Double,
    val pricedByVolumetric: Boolean,
    val categoryMultiplier: Double,
    val baseAndWeightFee: Double,
    val fuelSurcharge: Double,
    val fragileSurcharge: Double,
    val shippingFee: Double,
    val insuranceFee: Double,
    val appCommission: Double,
    val totalAmount: Double
)

object RafeeqCatalog {
    const val BASE_URL = "https://rafeeq-cargo.cloud.run"

    val saudiCities = listOf(
        "الرياض", "جدة", "الدمام", "مكة المكرمة", "المدينة المنورة",
        "خميس مشيط", "أبها", "نجران", "جازان", "الخبر", "الطائف"
    )
    val yemenCities = listOf(
        "صنعاء", "عدن", "تعز", "المكلا", "إب", "سيئون", "مأرب", "الحديدة", "ذمار", "شبوة"
    )
    val cityCoords: Map<String, Pair<Double, Double>> = mapOf(
        "الرياض" to (24.7136 to 46.6753),
        "جدة" to (21.4858 to 39.1925),
        "الدمام" to (26.4207 to 50.0888),
        "مكة المكرمة" to (21.3891 to 39.8579),
        "المدينة المنورة" to (24.5247 to 39.5692),
        "خميس مشيط" to (18.3066 to 42.7294),
        "أبها" to (18.2164 to 42.5053),
        "نجران" to (17.5656 to 44.2289),
        "جازان" to (16.8892 to 42.5511),
        "الخبر" to (26.2172 to 50.1971),
        "الطائف" to (21.2703 to 40.4158),
        "صنعاء" to (15.3694 to 44.1910),
        "عدن" to (12.7855 to 45.0187),
        "تعز" to (13.5789 to 44.0219),
        "المكلا" to (14.5425 to 49.1242),
        "إب" to (13.9667 to 44.1833),
        "سيئون" to (15.9432 to 48.7873),
        "مأرب" to (15.4620 to 45.3258),
        "الحديدة" to (14.7978 to 42.9545),
        "ذمار" to (14.5426 to 44.4051),
        "شبوة" to (14.5377 to 46.8319)
    )
    val categories = listOf(
        "أغراض شخصية وهدايا",
        "عسل ومنتجات يمنية",
        "إلكترونيات وأجهزة",
        "ملابس ومنسوجات",
        "قطع غيار سيارات",
        "مستندات وأوراق رسمية",
        "معدات وأدوات تجارية",
        "شحن مبرد ومواد غذائية"
    )
    val paymentMethods = listOf(
        "mada_card" to "بطاقة مدى / فيزا (ضمان رفيق)",
        "saudi_bank" to "تحويل بنكي سعودي (الراجحي / الأهلي)",
        "kuraimi_yemen" to "بنك الكريمي / النجم (اليمن)"
    )

    fun normalizePhone(raw: String): String {
        val cleaned = raw.replace(Regex("[\\s\\-()]"), "")
        return if (cleaned.startsWith("00")) "+${cleaned.drop(2)}" else cleaned
    }

    fun validateMobilePhone(raw: String, country: String): Pair<Boolean, String> {
        val c = normalizePhone(raw)
        val sa = Regex("^(\\+9665\\d{8}|05\\d{8}|5\\d{8})$")
        val ye = Regex("^(\\+9677[01378]\\d{7}|0?7[01378]\\d{7})$")
        return when (country) {
            "SA" -> if (sa.matches(c)) true to c else false to "أدخل رقم جوال سعودي صحيح (05XXXXXXXX أو +9665XXXXXXXX)"
            "YE" -> if (ye.matches(c)) true to c else false to "أدخل رقم جوال يمني صحيح (77/78/73/71/70XXXXXXX أو +967...)"
            else -> if (sa.matches(c) || ye.matches(c)) true to c else false to "أدخل رقم جوال سعودي أو يمني صحيح"
        }
    }

    fun calculateQuote(
        company: ShippingCompany,
        weightKg: Double,
        lengthCm: Int,
        widthCm: Int,
        heightCm: Int,
        category: String,
        fragile: Boolean,
        insured: Boolean,
        declaredValue: Double,
        commissionRatePercent: Double,
        minCommission: Double
    ): InternationalQuote {
        val actual = max(0.5, weightKg)
        val divisor = max(1000, company.volumetricDivisor)
        val vol = ((lengthCm * widthCm * heightCm).toDouble() / divisor * 100.0).roundToInt() / 100.0
        val chargeable = max(actual, vol)
        val mult = company.categoryMultipliers[category] ?: 1.0
        val baseAndWeight = ((company.baseFee + chargeable * company.pricePerKg) * mult).roundToInt().toDouble()
        val fuel = (baseAndWeight * (company.fuelSurchargePercent / 100.0)).roundToInt().toDouble()
        val fragileFee = if (fragile) company.fragileFee else 0.0
        val shipping = max(company.minShippingFee, baseAndWeight + fuel + fragileFee)
        val insurance = if (insured && company.supportsInsurance && declaredValue > 0) {
            max(10.0, (declaredValue * 0.02).roundToInt().toDouble())
        } else 0.0
        val commission = max(minCommission, (shipping * (commissionRatePercent / 100.0)).roundToInt().toDouble())
        return InternationalQuote(
            actualWeightKg = actual,
            volumetricWeightKg = vol,
            chargeableWeightKg = chargeable,
            pricedByVolumetric = vol > actual,
            categoryMultiplier = mult,
            baseAndWeightFee = baseAndWeight,
            fuelSurcharge = fuel,
            fragileSurcharge = fragileFee,
            shippingFee = shipping,
            insuranceFee = insurance,
            appCommission = commission,
            totalAmount = shipping + insurance + commission
        )
    }
}
