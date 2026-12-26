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
    var accountId by mutableStateOf("")
    var userEmail by mutableStateOf("")
    var userPhone by mutableStateOf("")

    val isLoggedIn: Boolean
        get() = accountId.startsWith("mob_") && userEmail.isNotBlank()

    val activeAccountKey: String
        get() = accountId.ifBlank { deviceId }

    val banners = mutableStateListOf<BannerItem>()
    val companies = mutableStateListOf<ShippingCompany>()
    val shipments = mutableStateListOf<Shipment>()
    val quotes = mutableStateListOf<ShipmentQuote>()
    val notifications = mutableStateListOf<AppNotification>()

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences("rafeeq_prefs", Context.MODE_PRIVATE)
        if (deviceId.isBlank()) {
            var id = prefs.getString("device_id", null)
            if (id.isNullOrBlank()) {
                id = UUID.randomUUID().toString().replace("-", "").take(20)
                prefs.edit().putString("device_id", id).apply()
            }
            deviceId = id
        }
        accountId = prefs.getString("account_id", "") ?: ""
        userEmail = prefs.getString("user_email", "") ?: ""
        userPhone = prefs.getString("user_phone", "") ?: ""
        syncAll()
    }

    fun loginWithEmailAndPhone(
        context: Context,
        email: String,
        phone: String,
        onDone: (Boolean) -> Unit
    ) {
        val cleanEmail = email.trim().lowercase()
        val (phoneOk, phoneResult) = RafeeqCatalog.validateMobilePhone(phone, "ANY")
        if (!cleanEmail.contains("@") || cleanEmail.length < 5) {
            toastMessage = "يرجى إدخال بريد إلكتروني صحيح"
            onDone(false)
            return
        }
        if (!phoneOk) {
            toastMessage = phoneResult
            onDone(false)
            return
        }

        viewModelScope.launch {
            isSubmitting = true
            try {
                val (result, errMsg) = withContext(Dispatchers.IO) {
                    try {
                        val conn = URL("${RafeeqCatalog.BASE_URL}/api/mobile/login")
                            .openConnection() as HttpURLConnection
                        conn.requestMethod = "POST"
                        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                        conn.doOutput = true
                        conn.connectTimeout = 9000
                        conn.readTimeout = 9000

                        val payload = JSONObject().apply {
                            put("email", cleanEmail)
                            put("phone", phoneResult)
                        }
                        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                            it.write(payload.toString())
                        }

                        val code = conn.responseCode
                        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                        val json = JSONObject(stream?.bufferedReader()?.readText() ?: "{}")
                        if (code in 200..299) {
                            Triple(
                                json.optString("accountId", ""),
                                json.optString("email", cleanEmail),
                                json.optString("phone", phoneResult)
                            ) to null
                        } else {
                            null to json.optString("error", "تعذر تسجيل الدخول")
                        }
                    } catch (_: Exception) {
                        null to "تعذر الاتصال بمنصة رفيق — تحقق من الإنترنت"
                    }
                }

                if (result != null && result.first.isNotBlank()) {
                    accountId = result.first
                    userEmail = result.second
                    userPhone = result.third
                    context.getSharedPreferences("rafeeq_prefs", Context.MODE_PRIVATE)
                        .edit()
                        .putString("account_id", accountId)
                        .putString("user_email", userEmail)
                        .putString("user_phone", userPhone)
                        .apply()
                    toastMessage = "تم تسجيل الدخول بنجاح وجلب شحناتك"
                    fetchMyShipments()
                    onDone(true)
                } else {
                    toastMessage = errMsg ?: "تعذر تسجيل الدخول"
                    onDone(false)
                }
            } finally {
                isSubmitting = false
            }
        }
    }

    fun logout(context: Context) {
        accountId = ""
        userEmail = ""
        userPhone = ""
        context.getSharedPreferences("rafeeq_prefs", Context.MODE_PRIVATE)
            .edit()
            .remove("account_id")
            .remove("user_email")
            .remove("user_phone")
            .apply()
        shipments.clear()
        quotes.clear()
        notifications.clear()
        toastMessage = "تم تسجيل الخروج من الحساب"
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
        val key = activeAccountKey
        if (key.isBlank()) return@withContext
        try {
            val conn = URL("${RafeeqCatalog.BASE_URL}/api/mobile/shipments?accountId=$key")
                .openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            if (conn.responseCode != 200) return@withContext

            val body = conn.inputStream.bufferedReader().readText()
            val root = JSONObject(body)

            val shipArr = root.optJSONArray("shipments") ?: JSONArray()
            val shipList = mutableListOf<Shipment>()
            for (i in 0 until shipArr.length()) {
                shipList.add(parseShipment(shipArr.getJSONObject(i)))
            }

            val quotesArr = root.optJSONArray("quotes") ?: JSONArray()
            val quoteList = mutableListOf<ShipmentQuote>()
            for (i in 0 until quotesArr.length()) {
                val q = quotesArr.getJSONObject(i)
                quoteList.add(
                    ShipmentQuote(
                        id = q.optString("id", ""),
                        shipmentId = q.optString("shipmentId", ""),
                        trackingCode = q.optString("trackingCode", ""),
                        companyId = q.optString("companyId", ""),
                        companyName = q.optString("companyName", ""),
                        companyPhone = q.optString("companyPhone", ""),
                        serviceScope = ServiceScope.fromApi(q.optString("serviceScope", "door_to_door")),
                        quotedPrice = q.optDouble("quotedPrice", 0.0),
                        appCommission = q.optDouble("appCommission", 0.0),
                        totalAmount = q.optDouble("totalAmount", 0.0),
                        estimatedDeliveryDate = q.optString("estimatedDeliveryDate", ""),
                        notes = q.optString("notes", ""),
                        status = q.optString("status", "pending")
                    )
                )
            }

            val notifArr = root.optJSONArray("notifications") ?: JSONArray()
            val notifList = mutableListOf<AppNotification>()
            for (i in 0 until notifArr.length()) {
                val n = notifArr.getJSONObject(i)
                notifList.add(
                    AppNotification(
                        id = n.optString("id", ""),
                        trackingCode = n.optString("trackingCode", ""),
                        title = n.optString("title", ""),
                        message = n.optString("message", ""),
                        isRead = n.optBoolean("isRead", false),
                        createdAt = n.optString("createdAt", "")
                    )
                )
            }

            withContext(Dispatchers.Main) {
                shipments.clear()
                shipments.addAll(shipList)
                quotes.clear()
                quotes.addAll(quoteList)
                notifications.clear()
                notifications.addAll(notifList)
            }
        } catch (_: Exception) {
            // keep existing lists
        }
    }

    fun createShipmentRequestRemote(
        direction: ShippingDirection,
        originCity: String,
        destinationCity: String,
        category: String,
        weightKg: Double,
        lengthCm: Int,
        widthCm: Int,
        heightCm: Int,
        fragile: Boolean,
        declaredValue: Double,
        senderName: String,
        senderPhone: String,
        pickupLat: Double,
        pickupLng: Double,
        pickupAddress: String,
        receiverName: String,
        receiverPhone: String,
        receiverAddress: String,
        shipmentPhotos: List<String>,
        notes: String,
        onCreated: (Shipment) -> Unit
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
                        conn.connectTimeout = 15000
                        conn.readTimeout = 15000

                        val photosArr = JSONArray()
                        shipmentPhotos.take(3).forEach { photosArr.put(it) }

                        val payload = JSONObject().apply {
                            put("accountId", activeAccountKey)
                            put("senderEmail", userEmail)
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
                            put("declaredValue", declaredValue)
                            put("senderName", senderName.trim())
                            put("senderPhone", senderPhone.trim())
                            put("pickupLat", pickupLat)
                            put("pickupLng", pickupLng)
                            put("pickupAddress", pickupAddress.trim())
                            put("receiverName", receiverName.trim())
                            put("receiverPhone", receiverPhone.trim())
                            put("receiverAddress", receiverAddress.trim().ifBlank { destinationCity })
                            put("shipmentPhotos", photosArr)
                            put("notes", notes.trim())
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
                            null to json.optString("error", "تعذر إرسال طلب الشحن")
                        }
                    } catch (_: Exception) {
                        null to "تعذر الاتصال بمنصة رفيق — تحقق من الإنترنت"
                    }
                }

                if (created != null) {
                    shipments.add(0, created)
                    toastMessage = "تم تسجيل طلب الشحن ${created.trackingCode} وإرساله لشركات الشحن للتسعير"
                    onCreated(created)
                } else {
                    toastMessage = errMsg ?: "تعذر تسجيل طلب الشحن"
                }
            } finally {
                isSubmitting = false
            }
        }
    }

    fun acceptQuoteAndPayRemote(
        trackingCode: String,
        quoteId: String,
        paymentMethod: String,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            isSubmitting = true
            try {
                val (ok, errMsg) = withContext(Dispatchers.IO) {
                    try {
                        val conn = URL("${RafeeqCatalog.BASE_URL}/api/mobile/shipments/${trackingCode.trim().uppercase()}/accept-and-pay")
                            .openConnection() as HttpURLConnection
                        conn.requestMethod = "POST"
                        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                        conn.doOutput = true
                        conn.connectTimeout = 10000
                        conn.readTimeout = 10000

                        val payload = JSONObject().apply {
                            put("quoteId", quoteId)
                            put("paymentMethod", paymentMethod)
                        }
                        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                            it.write(payload.toString())
                        }

                        val code = conn.responseCode
                        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                        val json = JSONObject(stream?.bufferedReader()?.readText() ?: "{}")
                        if (code in 200..299) {
                            true to null
                        } else {
                            false to json.optString("error", "تعذر اعتماد التسعيرة والدفع")
                        }
                    } catch (_: Exception) {
                        false to "تعذر الاتصال بالخادم لإتمام السداد"
                    }
                }

                if (ok) {
                    toastMessage = "تم اعتماد التسعيرة وسداد التكلفة بضمان رفيق — تم إشعار الشركة للاستلام"
                    fetchMyShipments()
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
            companyPhone = json.optString("companyPhone", fallback?.companyPhone ?: ""),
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
            status = ShipmentStatus.fromApi(json.optString("status", "awaiting_quotes")),
            paymentStatus = json.optString("paymentStatus", fallback?.paymentStatus ?: "unpaid"),
            paymentMethod = json.optString("paymentMethod", fallback?.paymentMethod ?: ""),
            deliveryConfirmed = json.optBoolean("deliveryConfirmed", false),
            senderName = json.optString("senderName", fallback?.senderName ?: ""),
            senderPhone = json.optString("senderPhone", fallback?.senderPhone ?: ""),
            pickupLat = json.optDouble("pickupLat", fallback?.pickupLat ?: 24.7136),
            pickupLng = json.optDouble("pickupLng", fallback?.pickupLng ?: 46.6753),
            pickupAddress = json.optString("pickupAddress", fallback?.pickupAddress ?: ""),
            receiverName = json.optString("receiverName", fallback?.receiverName ?: ""),
            receiverPhone = json.optString("receiverPhone", fallback?.receiverPhone ?: ""),
            receiverAddress = json.optString("receiverAddress", fallback?.receiverAddress ?: ""),
            estimatedDeliveryDate = json.optString("estimatedDeliveryDate", fallback?.estimatedDeliveryDate ?: ""),
            shipmentPhotos = json.optJSONArray("shipmentPhotos").toStringList().ifEmpty { fallback?.shipmentPhotos ?: emptyList() },
            deliveryProofPhotos = json.optJSONArray("deliveryProofPhotos").toStringList().ifEmpty { fallback?.deliveryProofPhotos ?: emptyList() },
            timeline = events
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return List(length()) { optString(it) }.filter { it.isNotBlank() }
    }
}
