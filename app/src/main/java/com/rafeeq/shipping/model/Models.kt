package com.rafeeq.shipping.model

import kotlin.math.max
import kotlin.math.roundToInt

enum class ShippingDirection(val label: String) {
    SA_TO_YE("السعودية ⟵ اليمن"),
    YE_TO_SA("اليمن ⟵ السعودية")
}

enum class CompanyDirection(val label: String) {
    BOTH("الاتجاهين"),
    SA_TO_YE("السعودية ⟵ اليمن"),
    YE_TO_SA("اليمن ⟵ السعودية")
}

enum class ServiceScope(val label: String, val short: String) {
    DOOR_TO_DOOR("من الباب إلى الباب", "باب للباب"),
    BRANCH_TO_BRANCH("من الفرع إلى الفرع", "فرع للفرع"),
    DOOR_TO_BRANCH("من الباب إلى الفرع", "باب للفرع"),
    BRANCH_TO_DOOR("من الفرع إلى الباب", "فرع للباب")
}

enum class ShipmentStatus(val label: String) {
    PENDING("تم تسجيل الشحنة"),
    PICKED_UP("تم الاستلام من المرسل"),
    IN_TRANSIT("في الطريق للمنفذ"),
    CUSTOMS("التخليص الجمركي"),
    ARRIVED("وصلت لوجهة الاستلام"),
    DELIVERED("تم التسليم وتأكيد الوصول")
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
    val drawableKey: String,
    val isActive: Boolean = true
)

data class TimelineEvent(
    val title: String,
    val subtitle: String,
    val isCurrent: Boolean = false
)

data class Shipment(
    val id: String,
    val trackingCode: String,
    val direction: ShippingDirection,
    val originCity: String,
    val destinationCity: String,
    val companyName: String,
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
    val paymentMethod: String,
    val deliveryPin: String,
    val deliveryConfirmed: Boolean,
    val receiverName: String,
    val receiverPhone: String,
    val courierName: String,
    val courierOffice: String,
    val courierPhone: String,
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
    val saudiCities = listOf(
        "الرياض", "جدة", "الدمام", "مكة المكرمة", "المدينة المنورة",
        "خميس مشيط", "أبها", "نجران", "جازان", "الطائف"
    )
    val yemenCities = listOf(
        "صنعاء", "عدن", "تعز", "المكلا", "إب", "سيئون", "مأرب", "الحديدة", "ذمار", "شبوة"
    )
    val categories = listOf(
        "إلكترونيات وأجهزة",
        "أغراض شخصية وهدايا",
        "عسل ومنتجات يمنية",
        "ملابس ومنسوجات",
        "قطع غيار سيارات",
        "مستندات وأوراق رسمية",
        "معدات وأدوات تجارية",
        "شحن مبرد ومواد غذائية"
    )
    val paymentMethods = listOf(
        "بطاقة مدى / فيزا (ضمان رفيق)",
        "تحويل بنكي سعودي (الراجحي / الأهلي)",
        "بنك الكريمي / النجم (اليمن)",
        "الدفع عند الاستلام (COD)"
    )

    fun matchesCompany(
        company: ShippingCompany,
        direction: ShippingDirection,
        originCity: String,
        destinationCity: String,
        category: String,
        weightKg: Double,
        lengthCm: Int,
        widthCm: Int,
        heightCm: Int,
        fragile: Boolean,
        scopeFilter: ServiceScope?
    ): Boolean {
        if (!company.isActive) return false
        val dirOk = company.direction == CompanyDirection.BOTH ||
            (company.direction == CompanyDirection.SA_TO_YE && direction == ShippingDirection.SA_TO_YE) ||
            (company.direction == CompanyDirection.YE_TO_SA && direction == ShippingDirection.YE_TO_SA)
        if (!dirOk) return false
        if (company.originCities.isNotEmpty() && originCity !in company.originCities) return false
        if (company.destinationCities.isNotEmpty() && destinationCity !in company.destinationCities) return false
        if (company.acceptedCategories.isNotEmpty() && category !in company.acceptedCategories) return false

        val volWeight = (lengthCm * widthCm * heightCm).toDouble() / max(1000, company.volumetricDivisor)
        val chargeable = max(weightKg, volWeight)
        if (chargeable > company.maxWeightKg) return false
        if (fragile && !company.supportsFragile) return false
        if (scopeFilter != null && company.serviceScope != scopeFilter) return false
        return true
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
