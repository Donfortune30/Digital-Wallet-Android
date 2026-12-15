package com.donfortune.digitalwallet

import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class AuthSession(
    val token: String,
    val fullName: String
)

data class DeviceSession(
    val id: String, val deviceName: String, val createdAt: String,
    val lastActiveAt: String, val expiresAt: String, val isCurrent: Boolean
)

data class CustomerProfile(val fullName: String, val email: String, val phone: String, val address: String,
    val accountTier: Int, val accountStatus: String, val latestKycStatus: String)

class WalletApiException(message: String, val statusCode: Int) : IllegalStateException(message)

data class PublicSupportFaq(val id: Int, val question: String, val answer: String)
data class CustomerSupport(val email: String, val phone: String, val address: String, val faqs: List<PublicSupportFaq>)

data class BillPaymentReadiness(
    val provider: String,
    val providerActivationConfirmed: Boolean,
    val financialPartnerApproved: Boolean,
    val liveVendingEnabled: Boolean,
    val status: String,
    val message: String
)
data class BillPaymentOption(
    val code: String,
    val name: String,
    val description: String,
    val amount: Long? = null
)
data class BillPaymentHistoryItem(
    val id: String,
    val productCode: String,
    val amountKobo: Long,
    val currency: String,
    val status: String,
    val createdAt: String,
    val updatedAt: String,
    val completedAt: String?
)
data class BillPaymentStatusEvent(
    val eventType: String,
    val fromStatus: String?,
    val toStatus: String,
    val createdAt: String
)
data class BillCustomerValidation(
    val customerName: String,
    val customerId: String,
    val message: String,
    val validationId: String?
)
data class BillPaymentIntent(val transactionId: String, val status: String, val message: String)
data class PaystackCheckout(val reference: String, val authorizationUrl: String)
data class BankOption(val name: String, val code: String)
data class ResolvedBankAccount(val accountName: String, val verifiedAt: String)
data class SavedBeneficiary(val id: String, val bankName: String, val accountName: String, val maskedAccountNumber: String, val createdAt: String)
data class TransactionPinStatus(val isSet: Boolean, val isLocked: Boolean, val pinDigits: Int)
data class KycSubmission(
    val id: String,
    val documentType: String,
    val status: String,
    val submittedAt: String,
    val reviewedAt: String?,
    val reviewNote: String?
)
data class CustomerNotification(
    val id: String, val category: String, val title: String, val message: String,
    val reference: String?, val createdAt: String, val readAt: String?
)

data class ApiTransaction(
    val reference: String,
    val title: String,
    val amountKobo: Long,
    val currency: String,
    val status: String,
    val createdAt: String
)

data class ApiTransactionPage(
    val transactions: List<ApiTransaction>,
    val hasMore: Boolean,
    val offset: Int
)

object WalletApi {
    private const val BASE_URL = "https://digital-wallet-api-0qch.onrender.com"

    suspend fun getPublicSupport(): CustomerSupport {
        val response = request(path = "/v1/support")
        val details = response.optJSONObject("support") ?: JSONObject()
        val items = response.optJSONArray("faqs")
        val faqs = buildList {
            if (items != null) {
                for (index in 0 until items.length()) {
                    val item = items.optJSONObject(index) ?: continue
                    val id = item.optInt("id", -1)
                    val question = item.optString("question").trim()
                    val answer = item.optString("answer").trim()
                    if (id > 0 && question.isNotBlank() && answer.isNotBlank()) add(PublicSupportFaq(id, question, answer))
                }
            }
        }
        return CustomerSupport(
            email = details.optString("email").takeUnless { it == "null" }.orEmpty(),
            phone = details.optString("phone").takeUnless { it == "null" }.orEmpty(),
            address = details.optString("address").takeUnless { it == "null" }.orEmpty(),
            faqs = faqs
        )
    }

    suspend fun getBillPaymentReadiness(token: String): BillPaymentReadiness {
        val response = request(path = "/v1/bill-payments/readiness", token = token)
        return BillPaymentReadiness(
            provider = response.optString("provider", "monnify"),
            providerActivationConfirmed = response.optBoolean("providerActivationConfirmed"),
            financialPartnerApproved = response.optBoolean("financialPartnerApproved"),
            liveVendingEnabled = response.optBoolean("liveVendingEnabled"),
            status = response.optString("status", "preparation"),
            message = response.optString("message", "Bill payments are being prepared.")
        )
    }

    suspend fun getBillPaymentCategories(token: String): List<BillPaymentOption> {
        val response = request(path = "/v1/bill-payments/categories", token = token)
        return parseBillPaymentOptions(response.optJSONArray("categories") ?: response.optJSONObject("categories")?.optJSONArray("content") ?: response.optJSONObject("categories")?.optJSONArray("data"), listOf("categoryCode", "category_code", "code"),
            listOf("categoryName", "category_name", "name"), listOf("description", "categoryDescription"))
    }

    suspend fun getBillers(token: String, categoryCode: String): List<BillPaymentOption> {
        val encoded = URLEncoder.encode(categoryCode, Charsets.UTF_8.name())
        val response = request(path = "/v1/bill-payments/billers?categoryCode=$encoded", token = token)
        return parseBillPaymentOptions(response.optJSONArray("billers") ?: response.optJSONObject("billers")?.optJSONArray("content") ?: response.optJSONObject("billers")?.optJSONArray("data"), listOf("billerCode", "biller_code", "code"),
            listOf("billerName", "biller_name", "name"), listOf("description", "billerDescription"))
    }

    suspend fun getBillProducts(token: String, categoryCode: String, billerCode: String): List<BillPaymentOption> {
        val category = URLEncoder.encode(categoryCode, Charsets.UTF_8.name())
        val encoded = URLEncoder.encode(billerCode, Charsets.UTF_8.name())
        val response = request(path = "/v1/bill-payments/products?categoryCode=$category&billerCode=$encoded", token = token)
        return parseBillPaymentOptions(response.optJSONArray("products") ?: response.optJSONObject("products")?.optJSONArray("content") ?: response.optJSONObject("products")?.optJSONArray("data"), listOf("productCode", "product_code", "code"),
            listOf("productName", "product_name", "name"), listOf("description", "productDescription"))
    }

    suspend fun validateBillCustomer(token: String, categoryCode: String, billerCode: String, productCode: String, customerId: String): BillCustomerValidation {
        val response = request(
            path = "/v1/bill-payments/validate-customer",
            method = "POST",
            body = JSONObject().put("categoryCode", categoryCode).put("billerCode", billerCode)
                .put("productCode", productCode).put("customerId", customerId.trim()),
            token = token
        )
        val result = response.optJSONObject("validation") ?: throw IllegalStateException("The provider returned an invalid validation response.")
        val validationId = response.optString("validationId").takeUnless { it.isBlank() || it == "null" }
        val customerName = listOf("customerName", "customer_name", "name", "accountName")
            .firstNotNullOfOrNull { key -> result.optString(key).takeIf { it.isNotBlank() && it != "null" } }.orEmpty()
        val resolvedId = listOf("customerId", "customer_id", "meterNumber", "smartCardNumber")
            .firstNotNullOfOrNull { key -> result.optString(key).takeIf { it.isNotBlank() && it != "null" } }
            ?: customerId.trim()
        return BillCustomerValidation(customerName, resolvedId, "Customer details verified by Monnify.", validationId)
    }

    suspend fun prepareBillPaymentIntent(
        token: String,
        validationId: String,
        categoryCode: String,
        billerCode: String,
        productCode: String,
        amountKobo: Long,
        transactionPin: String,
        idempotencyKey: String
    ): BillPaymentIntent {
        val response = request(
            path = "/v1/bill-payments/transactions/intent",
            method = "POST",
            body = JSONObject()
                .put("validationId", validationId)
                .put("categoryCode", categoryCode)
                .put("billerCode", billerCode)
                .put("productCode", productCode)
                .put("amountKobo", amountKobo)
                .put("transactionPin", transactionPin)
                .put("idempotencyKey", idempotencyKey),
            token = token
        )
        val transactionId = response.optString("transactionId")
        if (transactionId.isBlank()) throw IllegalStateException("The transaction intent was not confirmed.")
        return BillPaymentIntent(
            transactionId = transactionId,
            status = response.optString("status", "validated"),
            message = response.optString("message", "Transaction prepared. No payment has been made.")
        )
    }

    private fun parseBillPaymentOptions(
        items: org.json.JSONArray?,
        codeKeys: List<String>,
        nameKeys: List<String>,
        descriptionKeys: List<String>
    ): List<BillPaymentOption> {
        if (items == null) return emptyList()
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                fun firstValue(keys: List<String>): String? = keys.firstNotNullOfOrNull { key ->
                    item.optString(key).trim().takeIf { it.isNotBlank() && it != "null" }
                }
                val code = firstValue(codeKeys) ?: continue
                val name = firstValue(nameKeys) ?: continue
                val description = firstValue(descriptionKeys).orEmpty()
                val amount = item.optLong("amount", -1L).takeIf { it > 0L }
                add(BillPaymentOption(code, name, description, amount))
            }
        }
    }

    suspend fun register(fullName: String, email: String, phone: String, password: String): AuthSession =
        request(
            path = "/v1/auth/register",
            method = "POST",
            body = JSONObject()
                .put("fullName", fullName)
                .put("email", email)
                .put("phone", phone)
                .put("password", password)
                .put("deviceName", currentDeviceName())
        ).toSession()

    suspend fun login(identifier: String, password: String): AuthSession =
        request(
            path = "/v1/auth/login",
            method = "POST",
            body = JSONObject()
                .put("identifier", identifier.trim())
                .put("password", password)
                .put("deviceName", currentDeviceName())
        ).toSession()

    private fun currentDeviceName(): String {
        val manufacturer = Build.MANUFACTURER.trim().replaceFirstChar { it.uppercase() }
        val model = Build.MODEL.trim()
        return listOf(manufacturer, model).filter { it.isNotBlank() }.distinct().joinToString(" ").take(120)
            .ifBlank { "Android device" }
    }

    suspend fun getDeviceSessions(token: String): List<DeviceSession> {
        val response = request(path = "/v1/me/sessions", token = token)
        val items = response.optJSONArray("sessions")
            ?: throw IllegalStateException("Your signed-in devices could not be loaded.")
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val id = item.optString("id")
                if (id.isNotBlank()) add(DeviceSession(
                    id, item.optString("deviceName", "Android device"),
                    item.optString("createdAt"), item.optString("lastActiveAt"),
                    item.optString("expiresAt"), item.optBoolean("isCurrent")
                ))
            }
        }
    }

    suspend fun revokeDeviceSession(token: String, sessionId: String) {
        val response = request(path = "/v1/me/sessions/$sessionId", method = "DELETE", token = token)
        if (!response.optBoolean("success") || !response.optBoolean("revoked")) {
            throw IllegalStateException("The device session was not revoked.")
        }
    }

    suspend fun revokeOtherDeviceSessions(token: String): Int {
        val response = request(path = "/v1/me/sessions/revoke-others", method = "POST", token = token)
        if (!response.optBoolean("success")) throw IllegalStateException("Other device sessions could not be signed out.")
        return response.optInt("revokedCount", 0)
    }

    suspend fun revokeCurrentDeviceSession(token: String) {
        val response = request(path = "/v1/me/sessions/current/revoke", method = "POST", token = token)
        if (!response.optBoolean("success") || !response.optBoolean("revoked")) {
            throw IllegalStateException("The current device session could not be signed out.")
        }
    }

    suspend fun getCustomerProfile(token: String): CustomerProfile {
        val profile = request(path = "/v1/me/profile", token = token).optJSONObject("profile")
            ?: throw IllegalStateException("Your profile could not be loaded.")
        return CustomerProfile(profile.optString("full_name"), profile.optString("email"),
            profile.optString("phone"), profile.optString("address").takeUnless { it == "null" }.orEmpty(),
            profile.optInt("account_tier", 1).coerceIn(1, 3), profile.optString("account_status", "active"),
            profile.optString("latest_kyc_status", "not_submitted").takeUnless { it == "null" } ?: "not_submitted")
    }

    suspend fun updateCustomerProfile(token: String, fullName: String, address: String): CustomerProfile {
        val response = request(path = "/v1/me/profile", method = "PATCH",
            body = JSONObject().put("fullName", fullName.trim()).put("address", address.trim()), token = token)
        if (response.optJSONObject("profile") == null) {
            throw IllegalStateException("The server did not confirm your profile update.")
        }
        return getCustomerProfile(token)
    }

    suspend fun getTransactionPinStatus(token: String): TransactionPinStatus {
        val response = request(path = "/v1/me/transaction-pin/status", token = token)
        return TransactionPinStatus(response.optBoolean("isSet"), response.optBoolean("isLocked"), response.optInt("pinDigits", 4))
    }

    suspend fun createTransactionPin(token: String, currentPassword: String, pin: String) {
        val response = request(path = "/v1/me/transaction-pin", method = "POST",
            body = JSONObject().put("currentPassword", currentPassword).put("pin", pin), token = token)
        if (!response.optBoolean("success") || !response.optBoolean("isSet")) {
            throw IllegalStateException("The server did not confirm your transaction PIN.")
        }
    }

    suspend fun changeTransactionPin(token: String, currentPin: String, newPin: String) {
        val response = request(path = "/v1/me/transaction-pin", method = "PUT",
            body = JSONObject().put("currentPin", currentPin).put("newPin", newPin), token = token)
        if (!response.optBoolean("success") || !response.optBoolean("isSet")) {
            throw IllegalStateException("The server did not confirm your transaction PIN update.")
        }
    }

    suspend fun resetTransactionPin(token: String, currentPassword: String, newPin: String) {
        val response = request(path = "/v1/me/transaction-pin/reset", method = "POST",
            body = JSONObject().put("currentPassword", currentPassword).put("newPin", newPin), token = token)
        if (!response.optBoolean("success") || !response.optBoolean("isSet")) {
            throw IllegalStateException("The server did not confirm your transaction PIN reset.")
        }
    }

    suspend fun verifyTransactionPin(token: String, pin: String) {
        val response = request(path = "/v1/me/transaction-pin/verify", method = "POST",
            body = JSONObject().put("pin", pin), token = token)
        if (!response.optBoolean("verified")) throw IllegalStateException("Transaction PIN verification failed.")
    }

    suspend fun changePassword(token: String, currentPassword: String, newPassword: String) {
        val response = request(path = "/v1/me/password", method = "POST",
            body = JSONObject().put("currentPassword", currentPassword).put("newPassword", newPassword), token = token)
        if (!response.optBoolean("success") || !response.optBoolean("sessionsRevoked")) {
            throw IllegalStateException("The server did not confirm that your password was changed securely.")
        }
    }

    suspend fun getWalletBalance(token: String): Double {
        val response = request(path = "/v1/wallet", token = token)
        val balanceKobo = response.optLong("balanceKobo", -1L)
        if (balanceKobo < 0L) throw IllegalStateException("The server returned an invalid wallet balance.")
        return balanceKobo / 100.0
    }

    suspend fun getBillPaymentHistory(token: String, limit: Int = 30, offset: Int = 0): List<BillPaymentHistoryItem> {
        val safeLimit = limit.coerceIn(1, 50)
        val safeOffset = offset.coerceIn(0, 10_000)
        val response = request(path = "/v1/bill-payments/transactions?limit=$safeLimit&offset=$safeOffset", token = token)
        val items = response.optJSONArray("transactions")
            ?: throw IllegalStateException("The server returned an invalid bill-payment history.")
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val id = item.optString("id")
                val amountKobo = item.optString("amountKobo").toLongOrNull() ?: item.optLong("amountKobo", -1L)
                if (id.isNotBlank() && amountKobo >= 0L) add(BillPaymentHistoryItem(
                    id = id,
                    productCode = item.optString("productCode"),
                    amountKobo = amountKobo,
                    currency = item.optString("currency", "NGN"),
                    status = item.optString("status", "pending"),
                    createdAt = item.optString("createdAt"),
                    updatedAt = item.optString("updatedAt"),
                    completedAt = item.optString("completedAt").takeUnless { it.isBlank() || it == "null" }
                ))
            }
        }
    }

    suspend fun getBillPaymentStatusEvents(token: String, transactionId: String): List<BillPaymentStatusEvent> {
        if (!transactionId.matches(Regex("[0-9a-fA-F-]{36}"))) {
            throw IllegalArgumentException("Invalid bill-payment transaction reference.")
        }
        val response = request(
            path = "/v1/bill-payments/transactions/$transactionId/events",
            token = token
        )
        val items = response.optJSONArray("events")
            ?: throw IllegalStateException("The transaction status timeline is unavailable.")
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val eventType = item.optString("eventType").takeIf {
                    it in setOf("intent_created", "provider_requery", "scheduled_provider_requery", "status_updated")
                } ?: "status_updated"
                val fromStatus = item.optString("fromStatus").takeUnless { it.isBlank() || it == "null" }
                val toStatus = item.optString("toStatus").takeIf {
                    it in setOf("created", "validated", "submitted", "pending", "succeeded", "failed", "reversed")
                } ?: "unknown"
                val createdAt = item.optString("createdAt")
                if (createdAt.isNotBlank()) add(BillPaymentStatusEvent(eventType, fromStatus, toStatus, createdAt))
            }
        }
    }

    suspend fun getTransactions(token: String, limit: Int = 50, offset: Int = 0): ApiTransactionPage {
        val safeLimit = limit.coerceIn(1, 100)
        val safeOffset = offset.coerceIn(0, 10_000)
        val response = request(path = "/v1/transactions?limit=$safeLimit&offset=$safeOffset", token = token)
        val items = response.optJSONArray("transactions")
            ?: throw IllegalStateException("The server returned an invalid transaction history.")
        val records = buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val reference = item.optString("reference")
                val amountKobo = item.optLong("amountKobo", -1L)
                if (reference.isNotBlank() && amountKobo > 0L) {
                    add(ApiTransaction(
                        reference = reference,
                        title = item.optString("title", "Wallet transaction").ifBlank { "Wallet transaction" },
                        amountKobo = amountKobo,
                        currency = item.optString("currency", "NGN").ifBlank { "NGN" },
                        status = item.optString("status", "pending"),
                        createdAt = item.optString("createdAt")
                    ))
                }
            }
        }
        val pagination = response.optJSONObject("pagination")
        val hasMore = pagination?.optBoolean("hasMore", records.size == safeLimit) ?: (records.size == safeLimit)
        return ApiTransactionPage(records, hasMore, safeOffset + records.size)
    }

    suspend fun getBanks(token: String): List<BankOption> {
        val response = request(path = "/v1/banks", token = token)
        val items = response.optJSONArray("banks")
            ?: throw IllegalStateException("The bank list is currently unavailable.")
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val name = item.optString("name").trim()
                val code = item.optString("code").trim()
                if (name.isNotBlank() && code.matches(Regex("\\d{2,6}"))) {
                    add(BankOption(name, code))
                }
            }
        }
    }

    suspend fun resolveBankAccount(token: String, accountNumber: String, bankCode: String): ResolvedBankAccount {
        val response = request(
            path = "/v1/bank-accounts/resolve",
            method = "POST",
            body = JSONObject().put("accountNumber", accountNumber).put("bankCode", bankCode),
            token = token
        )
        val status = response.optString("status")
        val accountName = response.optString("accountName").trim()
        val verifiedAt = response.optString("verifiedAt")
        if (status != "verified" || accountName.isBlank() || verifiedAt.isBlank()) {
            throw IllegalStateException("The bank provider did not return a verified account name.")
        }
        return ResolvedBankAccount(accountName, verifiedAt)
    }

    suspend fun getSavedBeneficiaries(token: String): List<SavedBeneficiary> {
        val response = request(path = "/v1/me/beneficiaries", token = token)
        val items = response.optJSONArray("beneficiaries")
            ?: throw IllegalStateException("Your saved beneficiaries are unavailable.")
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val id = item.optString("id")
                if (id.isNotBlank()) add(SavedBeneficiary(
                    id = id,
                    bankName = item.optString("bankName"),
                    accountName = item.optString("accountName"),
                    maskedAccountNumber = item.optString("maskedAccountNumber"),
                    createdAt = item.optString("createdAt")
                ))
            }
        }
    }

    suspend fun saveBeneficiary(token: String, accountNumber: String, bank: BankOption): SavedBeneficiary {
        val response = request(
            path = "/v1/me/beneficiaries",
            method = "POST",
            body = JSONObject()
                .put("accountNumber", accountNumber)
                .put("bankCode", bank.code)
                .put("bankName", bank.name)
                .put("consent", true),
            token = token
        )
        val item = response.optJSONObject("beneficiary")
            ?: throw IllegalStateException("The server did not confirm that the beneficiary was saved.")
        val id = item.optString("id")
        if (id.isBlank()) throw IllegalStateException("The server did not confirm that the beneficiary was saved.")
        return SavedBeneficiary(id, item.optString("bankName"), item.optString("accountName"),
            item.optString("maskedAccountNumber"), item.optString("createdAt"))
    }

    suspend fun deleteSavedBeneficiary(token: String, id: String) {
        request(path = "/v1/me/beneficiaries/$id", method = "DELETE", token = token)
    }

    suspend fun uploadProfilePhoto(token: String, photo: ByteArray, mimeType: String) {
        if (photo.isEmpty() || photo.size > 2 * 1024 * 1024 ||
            mimeType !in setOf("image/jpeg", "image/png", "image/webp")) {
            throw IllegalArgumentException("Choose a JPEG, PNG or WebP image up to 2 MB.")
        }
        photoRequest("/v1/me/profile/photo", "PUT", token, photo, mimeType)
    }

    suspend fun getProfilePhoto(token: String): ByteArray? =
        photoRequest("/v1/me/profile/photo", "GET", token, allowNotFound = true)

    suspend fun deleteProfilePhoto(token: String) {
        request(path = "/v1/me/profile/photo", method = "DELETE", token = token)
    }

    private suspend fun photoRequest(
        path: String,
        method: String,
        token: String,
        body: ByteArray? = null,
        mimeType: String = "application/octet-stream",
        allowNotFound: Boolean = false
    ): ByteArray? = withContext(Dispatchers.IO) {
        val connection = (URL(BASE_URL + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 20_000
            readTimeout = 20_000
            setRequestProperty("Accept", "image/jpeg, image/png, image/webp, application/json")
            setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", mimeType)
            }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body) }
            val status = connection.responseCode
            if (allowNotFound && status == 404) return@withContext null
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
            if (status !in 200..299) {
                val message = runCatching {
                    org.json.JSONObject(bytes.toString(Charsets.UTF_8)).optString("error")
                }.getOrNull().orEmpty().ifBlank {
                    "Profile photo request failed ($status)."
                }
                throw WalletApiException(message, status)
            }
            bytes
        } catch (error: java.net.SocketTimeoutException) {
            throw IllegalStateException("The wallet server took too long to respond. Please try again.")
        } catch (error: java.net.UnknownHostException) {
            throw IllegalStateException("Cannot reach the wallet server. Check your internet connection.")
        } finally {
            connection.disconnect()
        }
    }

    suspend fun getNotifications(token: String): Pair<List<CustomerNotification>, Int> {
        val response = request(path = "/v1/me/notifications?limit=100", token = token)
        val items = response.optJSONArray("notifications")
            ?: throw IllegalStateException("Your notifications are unavailable.")
        val notifications = buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val id = item.optString("id")
                if (id.isNotBlank()) add(CustomerNotification(
                    id = id,
                    category = item.optString("category", "account"),
                    title = item.optString("title", "Account update"),
                    message = item.optString("message"),
                    reference = item.optString("reference").takeUnless { it.isBlank() || it == "null" },
                    createdAt = item.optString("created_at"),
                    readAt = item.optString("read_at").takeUnless { it.isBlank() || it == "null" }
                ))
            }
        }
        return notifications to response.optInt("unreadCount", 0).coerceAtLeast(0)
    }

    suspend fun markNotificationRead(token: String, notificationId: String) {
        val response = request(path = "/v1/me/notifications/$notificationId/read", method = "PATCH", token = token)
        if (!response.optBoolean("success")) throw IllegalStateException("The notification could not be marked as read.")
    }

    suspend fun deleteNotification(token: String, notificationId: String) {
        val response = request(path = "/v1/me/notifications/$notificationId", method = "DELETE", token = token)
        if (!response.optBoolean("success")) throw IllegalStateException("The notification could not be deleted.")
    }

    suspend fun markAllNotificationsRead(token: String): Int {
        val response = request(path = "/v1/me/notifications/read-all", method = "PATCH", token = token)
        if (!response.optBoolean("success")) throw IllegalStateException("Notifications could not be marked as read.")
        return response.optInt("updatedCount", 0).coerceAtLeast(0)
    }

    suspend fun getKycSubmissions(token: String): List<KycSubmission> {
        val response = request(path = "/v1/me/kyc", token = token)
        val items = response.optJSONArray("submissions")
            ?: throw IllegalStateException("Your identity verification status is unavailable.")
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val id = item.optString("id")
                val status = item.optString("status").lowercase()
                if (id.isNotBlank() && status in setOf("pending", "approved", "rejected")) {
                    add(KycSubmission(
                        id = id,
                        documentType = item.optString("document_type"),
                        status = status,
                        submittedAt = item.optString("submitted_at"),
                        reviewedAt = item.optString("reviewed_at").takeUnless { it == "null" || it.isBlank() },
                        reviewNote = item.optString("review_note").takeUnless { it == "null" || it.isBlank() }
                    ))
                }
            }
        }
    }

    suspend fun uploadKycDocument(token: String, documentType: String, mimeType: String, document: ByteArray) {
        val allowedTypes = setOf("national_id", "passport", "drivers_license", "voters_card", "proof_of_address")
        val allowedMimes = setOf("application/pdf", "image/jpeg", "image/png", "image/webp")
        if (documentType !in allowedTypes || mimeType !in allowedMimes || document.isEmpty() || document.size > 5 * 1024 * 1024) {
            throw IllegalArgumentException("Choose a valid PDF or image up to 5 MB.")
        }
        withContext(Dispatchers.IO) {
            val connection = (URL(BASE_URL + "/v1/me/kyc").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", mimeType)
                setRequestProperty("X-KYC-Document-Type", documentType)
            }
            try {
                connection.outputStream.use { it.write(document) }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val json = if (responseText.isBlank()) JSONObject() else JSONObject(responseText)
                if (status !in 200..299) {
                    val message = json.optString("error").ifBlank {
                        when (status) {
                            401 -> "Your session has expired. Please sign in again."
                            409 -> "You already have an identity document awaiting review."
                            413 -> "The selected document is larger than 5 MB."
                            429 -> "Too many submissions. Please wait and try again."
                            else -> "Your identity document could not be submitted ($status)."
                        }
                    }
                    throw WalletApiException(message, status)
                }
                if (!json.optJSONObject("submission").let { it != null && it.optString("id").isNotBlank() }) {
                    throw IllegalStateException("The server did not confirm receipt of your identity document.")
                }
            } catch (error: java.net.SocketTimeoutException) {
                throw IllegalStateException("The secure upload took too long. Check your connection and refresh your status before retrying.")
            } catch (error: java.net.UnknownHostException) {
                throw IllegalStateException("Cannot reach the wallet server. Check your internet connection.")
            } finally {
                connection.disconnect()
            }
        }
    }

    suspend fun initializePaystackDeposit(token: String, amountKobo: Long): PaystackCheckout {
        val response = request(
            path = "/v1/payments/paystack/initialize",
            method = "POST",
            body = JSONObject().put("amountKobo", amountKobo),
            token = token
        )
        val reference = response.optString("reference")
        val authorizationUrl = response.optString("authorizationUrl")
        if (reference.isBlank() || !authorizationUrl.startsWith("https://")) {
            throw IllegalStateException("The payment provider returned an invalid checkout response.")
        }
        return PaystackCheckout(reference, authorizationUrl)
    }

    suspend fun verifyPaystackDeposit(token: String, reference: String): String {
        val response = request(
            path = "/v1/payments/paystack/verify",
            method = "POST",
            body = JSONObject().put("reference", reference),
            token = token
        )
        return response.optString("status", "pending")
    }

    private fun JSONObject.toSession(): AuthSession {
        val token = optString("token")
        val user = optJSONObject("user")
        val name = user?.optString("full_name").orEmpty()
        if (token.isBlank() || name.isBlank()) {
            throw IllegalStateException("The server returned an incomplete account response.")
        }
        return AuthSession(token, name)
    }

    private suspend fun request(
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        token: String? = null
    ): JSONObject = withContext(Dispatchers.IO) {
        val connection = (URL(BASE_URL + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 20_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            if (!token.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $token")
        }
        try {
            if (body != null) {
                connection.outputStream.use { output ->
                    output.write(body.toString().toByteArray(Charsets.UTF_8))
                }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = if (responseText.isBlank()) JSONObject() else JSONObject(responseText)
            if (status !in 200..299) {
                val baseMessage = json.optString("error").ifBlank {
                    when (status) {
                        401 -> "Your login details are incorrect or your session has expired."
                        409 -> "An account with these details already exists."
                        429 -> "Too many attempts. Please wait and try again."
                        else -> "The wallet server could not complete the request ($status)."
                    }
                }
                val retryAfter = json.optInt("retryAfterSeconds", 0).coerceIn(0, 900)
                val message = if (status == 429 && retryAfter > 0) {
                    "$baseMessage Try again in about $retryAfter seconds."
                } else baseMessage
                throw WalletApiException(message, status)
            }
            json
        } catch (error: java.net.SocketTimeoutException) {
            throw IllegalStateException("The wallet server took too long to respond. Please try again.")
        } catch (error: java.net.UnknownHostException) {
            throw IllegalStateException("Cannot reach the wallet server. Check your internet connection.")
        } finally {
            connection.disconnect()
        }
    }
}
