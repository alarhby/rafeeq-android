package com.rafeeq.shipping.data

import android.content.Context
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
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class RafeeqViewModel : ViewModel() {
    var commissionRatePercent by mutableDoubleStateOf(7.0)
    var minCommission by mutableDoubleStateOf(15.0)
    var announcement by mutableStateOf("")
    var supportPhone by mutableStateOf("+966 50 000 0000")
    var allowNewShipments by mutableStateOf(true)
    var quickCalcWeight by mutableIntStateOf(10)

    var isSyncing by mutableStateOf(false)
    var isConnected by mutableStateOf(false)
    var isSubmitting by mutableStateOf(false)
    var toastMessage by mutableStateOf<String?>(null)
    var deviceId by mutableStateOf("")

    val banners = mutableStateListOf<BannerItem>()
    val companies = mutableStateListOf<ShippingCompany>()
    val shipments = mutableStateListOf<Shipment>()

    fun initialize(context: Context) {
        if (deviceId.isBlank()) {
            val prefs = context.getSharedPreferences("rafeeq_prefs", Context.MODE_PRIVATE)
            var id = prefs.getString("device_id", null)
            if (id.isNullOrBlank()) {
                id = UUID.randomUUID().toString().replace("-", "").take(20)
                prefs.edit().putString("device_id", id).apply()
            }
            deviceId = id
        }
        syncAll()
    }

    fun syncAll() {
        viewModelScope.launch {
            isSyncing = true
            try {
                val catalogOk = fetchCatalog()
                fetchMyShipments()
                isConnected = catalogOk
            } finally {
                isSyncing = false
            }
        }
    }

    private suspend fun fetchCatalog(): Boolean = withContext(Dispatchers.IO) {
        try {
            val conn = URL("${RafeeqCatalog.BASE_URL}/api/mobile/catalog").openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            if (conn.responseCode != 200) return@withContext false

            val body = conn.inputStream.bufferedReader().readText()
            val root = JSONObject(body)

            val settingsObj = root.optJSONObject("settings")
            val parsedRate = settingsObj?.optDouble("commissionRate", 7.0) ?: 7.0
            val parsedMinComm = settingsObj?.optDouble("minCommission", 15.0) ?: 15.0
            val parsedAnnouncement = settingsObj?.optString("announcement", "") ?: ""
            val parsedSupport = settingsObj?.optString("supportPhone", "+966 50 000 0000") ?: "+966 50 000 0000"
            val parsedAllow = settingsObj?.optBoolean("allowNewShipments", true) ?: true

            val parsedBanners = mutableListOf<BannerItem>()
            val bannersArr = root.optJSONArray("banners") ?: JSONArray()
            for (i in 0 until bannersArr.length()) {
                val b = bannersArr.getJSONObject(i)
                parsedBanners.add(
                    BannerItem(
                        id = b.optString("id", "b$i"),
                        title = b.optString("title", ""),
                        subtitle = b.optString("subtitle", ""),
                        badge = b.optString("badge", ""),
                        imageUrl = b.optString("imageUrl", ""),
                        isActive = b.optBoolean("isActive", true)
                    )
                )
            }

            val parsedCompanies = mutableListOf<ShippingCompany>()
            val compArr = root.optJSONArray("companies") ?: JSONArray()
            for (i in 0 until compArr.length()) {
                val c = compArr.getJSONObject(i)
                val multMap = mutableMapOf<String, Double>()
                val multObj = c.optJSONObject("categoryMultipliers")
                if (multObj != null) {
                    val keys = multObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        multMap[k] = multObj.optDouble(k, 1.0)
                    }
                }
                parsedCompanies.add(
                    ShippingCompany(
                        id = c.optString("id", "c$i"),
                        name = c.optString("name", ""),
                        code = c.optString("code", ""),
                        direction = CompanyDirection.fromApi(c.optString("direction", "both")),
                        serviceScope = ServiceScope.fromApi(c.optString("serviceScope", "door_to_door")),
                        acceptedCategories = c.optJSONArray("acceptedCategories").toStringList(),
                        originCities = c.optJSONArray("originCities").toStringList(),
                        destinationCities = c.optJSONArray("destinationCities").toStringList(),
                        maxWeightKg = c.optDouble("maxWeightKg", 500.0),
                        supportsFragile = c.optBoolean("supportsFragile", true),
                        supportsInsurance = c.optBoolean("supportsInsurance", false),
                        baseFee = c.optDouble("baseFee", 45.0),
                        pricePerKg = c.optDouble("pricePerKg", 12.0),
                        minShippingFee = c.optDouble("minShippingFee", 50.0),
                        volumetricDivisor = c.optInt("volumetricDivisor", 5000),
                        fuelSurchargePercent = c.optDouble("fuelSurchargePercent", 0.0),
                        fragileFee = c.optDouble("fragileFee", 0.0),
                        categoryMultipliers = multMap,
                        estimatedDays = c.optString("estimatedDays", "2 - 4 أيام"),
                        rating = c.optDouble("rating", 4.8),
                        phone = c.optString("phone", ""),
                        borderCrossing = c.optString("borderCrossing", "منفذ الوديعة"),
                        isActive = c.optBoolean("isActive", true)
                    )
                )
            }

            withContext(Dispatchers.Main) {
                commissionRatePercent = parsedRate
                minCommission = parsedMinComm
                announcement = parsedAnnouncement
                supportPhone = parsedSupport
                allowNewShipments = parsedAllow
                banners.clear()
                banners.addAll(parsedBanners)
                companies.clear()
                companies.addAll(parsedCompanies)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun fetchMyShipments() = withContext(Dispatchers.IO) {
        if (deviceId.isBlank()) return@withContext
        try {
            val conn = URL("${RafeeqCatalog.BASE_URL}/api/mobile/shipments?deviceId=$deviceId")
                .openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            if (conn.responseCode != 200) return@withContext

            val body = conn.inputStream.bufferedReader().readText()
            val arr = JSONObject(body).optJSONArray("shipments") ?: JSONArray()
            val list = mutableListOf<Shipment>()
            for (i in 0 until arr.length()) {
                list.add(parseShipment(arr.getJSONObject(i)))
            }
            withContext(Dispatchers.Main) {
                shipments.clear()
                shipments.addAll(list)
            }
        } catch (_: Exception) {
            // keep existing list
        }
    }

    fun createShipmentRemote(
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
        senderName: String,
        senderPhone: String,
        receiverName: String,
        receiverPhone: String,
        paymentMethodId: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            isSubmitting = true
            try {
                val (created, errMsg) = withContext(Dispatchers.IO) {
                    try {
                        val conn = URL("${RafeeqCatalog.BASE_URL}/api/mobile/shipments")
                            .openConnection() as HttpURLConnection
                        conn.requestMethod = "POST"
                        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                        conn.doOutput = true
                        conn.connectTimeout = 10000
                        conn.readTimeout = 10000

                        val payload = JSONObject().apply {
                            put("deviceId", deviceId)
                            put("companyId", company.id)
                            put("direction", direction.apiValue)
                            put("originCity", originCity)
                            put("destinationCity", destinationCity)
                            put("category", category)
                            put("weightKg", weightKg)
                            put("lengthCm", lengthCm)
                            put("widthCm", widthCm)
                            put("heightCm", heightCm)
                            put("piecesCount", 1)
                            put("fragile", fragile)
                            put("insured", insured)
                            put("declaredValue", declaredValue)
                            put("senderName", senderName.ifBlank { "مرسل من تطبيق رفيق" })
                            put("senderPhone", senderPhone.ifBlank { "0500000000" })
                            put("receiverName", receiverName)
                            put("receiverPhone", receiverPhone)
                            put("paymentMethod", paymentMethodId)
                            put("payNow", paymentMethodId != "cod")
                        }

                        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                            it.write(payload.toString())
                        }

                        val code = conn.responseCode
                        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                        val text = stream?.bufferedReader()?.readText() ?: "{}"
                        val json = JSONObject(text)
                        if (code in 200..299) {
                            parseShipment(json.getJSONObject("shipment")) to null
                        } else {
                            null to json.optString("error", "تعذر تسجيل الشحنة")
                        }
                    } catch (_: Exception) {
                        null to "تعذر الاتصال بمنصة رفيق — تحقق من الإنترنت"
                    }
                }

                if (created != null) {
                    shipments.add(0, created)
                    toastMessage = "تم تسجيل الشحنة ${created.trackingCode} وربطها بلوحة التحكم (OTP: ${created.deliveryPin})"
                    onCreated(created.trackingCode)
                } else {
                    toastMessage = errMsg ?: "تعذر تسجيل الشحنة"
                }
            } finally {
                isSubmitting = false
            }
        }
    }

    fun confirmDeliveryRemote(trackingCode: String, pin: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            isSubmitting = true
            try {
                val (updated, errMsg) = withContext(Dispatchers.IO) {
                    try {
                        val conn = URL("${RafeeqCatalog.BASE_URL}/api/mobile/shipments/${trackingCode.trim().uppercase()}/confirm-delivery")
                            .openConnection() as HttpURLConnection
                        conn.requestMethod = "POST"
                        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                        conn.doOutput = true
                        conn.connectTimeout = 8000
                        conn.readTimeout = 8000

                        val payload = JSONObject().apply {
                            put("pin", pin.trim())
                            put("deviceId", deviceId)
                        }
                        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                            it.write(payload.toString())
                        }

                        val code = conn.responseCode
                        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                        val json = JSONObject(stream?.bufferedReader()?.readText() ?: "{}")
                        if (code in 200..299) {
                            parseShipment(json.getJSONObject("shipment")) to null
                        } else {
                            null to json.optString("error", "رمز الاستلام غير صحيح")
                        }
                    } catch (_: Exception) {
                        null to "تعذر الاتصال بالخادم لتأكيد الاستلام"
                    }
                }

                if (updated != null) {
                    val idx = shipments.indexOfFirst { it.trackingCode.equals(updated.trackingCode, ignoreCase = true) }
                    if (idx >= 0) shipments[idx] = updated else shipments.add(0, updated)
                    toastMessage = "تم تأكيد استلام الشحنة ${updated.trackingCode} بنجاح"
                    onDone(true)
                } else {
                    toastMessage = errMsg
                    onDone(false)
                }
            } finally {
                isSubmitting = false
            }
        }
    }

    fun lookupRemoteTracking(code: String, onResult: (Shipment?) -> Unit) {
        val clean = code.trim().uppercase()
        val local = shipments.find { it.trackingCode.equals(clean, ignoreCase = true) }
        viewModelScope.launch {
            val remote = withContext(Dispatchers.IO) {
                try {
                    val conn = URL("${RafeeqCatalog.BASE_URL}/api/track/$clean")
                        .openConnection() as HttpURLConnection
                    conn.connectTimeout = 7000
                    conn.readTimeout = 7000
                    if (conn.responseCode == 200) {
                        parseShipment(JSONObject(conn.inputStream.bufferedReader().readText()), local)
                    } else null
                } catch (_: Exception) {
                    null
                }
            }
            onResult(remote ?: local)
        }
    }

    private fun parseShipment(json: JSONObject, fallback: Shipment? = null): Shipment {
        val timelineArr = json.optJSONArray("timeline") ?: JSONArray()
        val events = mutableListOf<TimelineEvent>()
        for (i in timelineArr.length() - 1 downTo 0) {
            val ev = timelineArr.getJSONObject(i)
            events.add(
                TimelineEvent(
                    title = ev.optString("label", "تحديث شحنة"),
                    subtitle = listOf(ev.optString("location", ""), ev.optString("note", ""))
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    isCurrent = i == timelineArr.length() - 1
                )
            )
        }
        return Shipment(
            id = json.optString("id", fallback?.id ?: ""),
            trackingCode = json.optString("trackingCode", fallback?.trackingCode ?: ""),
            direction = ShippingDirection.fromApi(json.optString("direction", "sa_to_ye")),
            originCity = json.optString("originCity", fallback?.originCity ?: ""),
            destinationCity = json.optString("destinationCity", fallback?.destinationCity ?: ""),
            borderCrossing = json.optString("borderCrossing", fallback?.borderCrossing ?: "منفذ الوديعة"),
            companyName = json.optString("companyName", fallback?.companyName ?: ""),
            companyPhone = json.optString("companyPhone", fallback?.companyPhone ?: supportPhone),
            serviceScope = ServiceScope.fromApi(json.optString("serviceScope", "door_to_door")),
            category = json.optString("category", fallback?.category ?: ""),
            actualWeightKg = json.optDouble("weightKg", fallback?.actualWeightKg ?: 1.0),
            volumetricWeightKg = json.optDouble("volumetricWeightKg", fallback?.volumetricWeightKg ?: 1.0),
            chargeableWeightKg = json.optDouble("chargeableWeightKg", json.optDouble("weightKg", 1.0)),
            lengthCm = json.optInt("lengthCm", fallback?.lengthCm ?: 30),
            widthCm = json.optInt("widthCm", fallback?.widthCm ?: 25),
            heightCm = json.optInt("heightCm", fallback?.heightCm ?: 20),
            shippingFee = json.optDouble("shippingFee", fallback?.shippingFee ?: 0.0),
            insuranceFee = json.optDouble("insuranceFee", fallback?.insuranceFee ?: 0.0),
            appCommission = json.optDouble("appCommission", fallback?.appCommission ?: 0.0),
            totalAmount = json.optDouble("totalAmount", fallback?.totalAmount ?: 0.0),
            status = ShipmentStatus.fromApi(json.optString("status", "pending")),
            paymentStatus = json.optString("paymentStatus", fallback?.paymentStatus ?: "unpaid"),
            paymentMethod = json.optString("paymentMethod", fallback?.paymentMethod ?: ""),
            deliveryPin = json.optString("deliveryPin", fallback?.deliveryPin ?: ""),
            deliveryConfirmed = json.optBoolean("deliveryConfirmed", false),
            receiverName = json.optString("receiverName", fallback?.receiverName ?: ""),
            receiverPhone = json.optString("receiverPhone", fallback?.receiverPhone ?: ""),
            timeline = events
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return List(length()) { optString(it) }.filter { it.isNotBlank() }
    }
}
