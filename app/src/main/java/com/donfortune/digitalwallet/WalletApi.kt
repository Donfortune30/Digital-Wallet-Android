package com.donfortune.digitalwallet

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AuthSession(
    val token: String,
    val fullName: String
)

class WalletApiException(message: String, val statusCode: Int) : IllegalStateException(message)

data class PaystackCheckout(val reference: String, val authorizationUrl: String)
data class WalletBank(val name: String, val code: String)
data class ResolvedBankAccount(val accountName: String, val accountNumberMasked: String)
data class ApiTransaction(
    val reference: String,
    val amountKobo: Long,
    val status: String,
    val createdAt: String
)

object WalletApi {
    private const val BASE_URL = "https://digital-wallet-api-0qch.onrender.com"

    suspend fun register(fullName: String, email: String, phone: String, password: String): AuthSession =
        request(
            path = "/v1/auth/register",
            method = "POST",
            body = JSONObject()
                .put("fullName", fullName)
                .put("email", email)
                .put("phone", phone)
                .put("password", password)
        ).toSession()

    suspend fun login(identifier: String, password: String): AuthSession =
        request(
            path = "/v1/auth/login",
            method = "POST",
            body = JSONObject()
                .put("identifier", identifier.trim())
                .put("password", password)
        ).toSession()

    suspend fun getWalletBalance(token: String): Double {
        val response = request(path = "/v1/wallet", token = token)
        val balanceKobo = response.optLong("balanceKobo", -1L)
        if (balanceKobo < 0L) throw IllegalStateException("The server returned an invalid wallet balance.")
        return balanceKobo / 100.0
    }

    suspend fun getTransactions(token: String): List<ApiTransaction> {
        val response = request(path = "/v1/transactions?limit=50", token = token)
        val items = response.optJSONArray("transactions")
            ?: throw IllegalStateException("The server returned an invalid transaction history.")
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val reference = item.optString("reference")
                val amountKobo = item.optLong("amountKobo", -1L)
                if (reference.isNotBlank() && amountKobo > 0L) {
                    add(ApiTransaction(
                        reference = reference,
                        amountKobo = amountKobo,
                        status = item.optString("status", "pending"),
                        createdAt = item.optString("createdAt")
                    ))
                }
            }
        }
    }

    
    suspend fun getBanks(token: String): List<WalletBank> {
        val response = request(path = "/v1/banks", token = token)
        val data = response.optJSONObject("data") ?: response
        val items = data.optJSONArray("banks")
            ?: throw IllegalStateException("The bank list is currently unavailable.")
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                if (item.optBoolean("active", true)) {
                    val name = item.optString("name").trim()
                    val code = item.optString("code").trim()
                    if (name.isNotBlank() && code.matches(Regex("\\d{3,10}"))) add(WalletBank(name, code))
                }
            }
        }.sortedBy { it.name }
    }

    suspend fun resolveBankAccount(token: String, bankCode: String, accountNumber: String): ResolvedBankAccount {
        require(accountNumber.matches(Regex("\\d{10}"))) { "Enter a valid 10-digit account number." }
        require(bankCode.matches(Regex("\\d{3,10}"))) { "Select a valid bank." }
        val response = request(
            path = "/v1/beneficiaries/resolve",
            method = "POST",
            body = JSONObject().put("bankCode", bankCode).put("accountNumber", accountNumber),
            token = token
        )
        val data = response.optJSONObject("data") ?: response
        val verification = data.optJSONObject("verification") ?: data
        val name = verification.optString("accountName").trim()
        val masked = verification.optString("accountNumberMasked").trim()
        if (name.isBlank() || masked.isBlank()) {
            throw IllegalStateException("The bank provider did not return a verified account name. Please try again.")
        }
        return ResolvedBankAccount(name, masked)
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
                val message = json.optString("error").ifBlank {
                    when (status) {
                        401 -> "Your login details are incorrect or your session has expired."
                        409 -> "An account with these details already exists."
                        429 -> "Too many attempts. Please wait and try again."
                        else -> "The wallet server could not complete the request ($status)."
                    }
                }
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
