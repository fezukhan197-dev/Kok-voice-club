package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RechargeOrderCreationResult(
    val orderId: String,
    val txId: String,
    val packageId: String,
    val amountInr: Int,
    val coins: Long,
    val status: String,
    val gatewayConfigured: Boolean,
    val gatewayProvider: String,
    val gatewayOrderId: String,
    val gatewayKeyId: String,
    val upiDeepLink: String,
    val message: String
)

data class RechargePaymentVerificationResult(
    val orderId: String,
    val txId: String,
    val status: String,
    val coinsCredited: Long,
    val message: String
)

class WalletPaymentClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private fun resolveBaseUrl(): String {
        val baseUrl = BuildConfig.VOICE_TOKEN_SERVER_URL.trim().trimEnd('/')
        if (baseUrl.isEmpty() || baseUrl == "YOUR_VOICE_TOKEN_SERVER_URL") {
            throw IllegalStateException(
                "Payment verification server is not configured (set VOICE_TOKEN_SERVER_URL in Secrets)."
            )
        }
        return baseUrl
    }

    suspend fun createRechargeOrder(
        packageId: String,
        paymentMethod: String,
        firebaseIdToken: String
    ): Result<RechargeOrderCreationResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = resolveBaseUrl()
            val bodyJson = JSONObject()
                .put("packageId", packageId)
                .put("paymentMethod", paymentMethod)
                .toString()

            val request = Request.Builder()
                .url("$baseUrl/api/wallet/create-order")
                .header("Authorization", "Bearer $firebaseIdToken")
                .header("Content-Type", "application/json")
                .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (!response.isSuccessful) {
                    val serverMsg = json?.optString("error")?.takeIf { it.isNotBlank() }
                    throw IllegalStateException(serverMsg ?: "Could not initiate payment order (${response.code}).")
                }
                if (json == null) throw IllegalStateException("Invalid response from payment server.")
                RechargeOrderCreationResult(
                    orderId = json.getString("orderId"),
                    txId = json.optString("txId"),
                    packageId = json.optString("packageId", packageId),
                    amountInr = json.optInt("amountInr"),
                    coins = json.optLong("coins"),
                    status = json.optString("status", "PENDING"),
                    gatewayConfigured = json.optBoolean("gatewayConfigured", false),
                    gatewayProvider = json.optString("gatewayProvider", "UPI/RAZORPAY"),
                    gatewayOrderId = json.optString("gatewayOrderId"),
                    gatewayKeyId = json.optString("gatewayKeyId"),
                    upiDeepLink = json.optString("upiDeepLink"),
                    message = json.optString("message", "Order created.")
                )
            }
        }
    }

    suspend fun verifyRechargePayment(
        orderId: String,
        gatewayOrderId: String,
        gatewayPaymentId: String,
        gatewaySignature: String,
        upiReference: String,
        firebaseIdToken: String
    ): Result<RechargePaymentVerificationResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = resolveBaseUrl()
            val bodyJson = JSONObject()
                .put("orderId", orderId)
                .put("gatewayOrderId", gatewayOrderId)
                .put("gatewayPaymentId", gatewayPaymentId)
                .put("gatewaySignature", gatewaySignature)
                .put("upiReference", upiReference)
                .toString()

            val request = Request.Builder()
                .url("$baseUrl/api/wallet/verify-payment")
                .header("Authorization", "Bearer $firebaseIdToken")
                .header("Content-Type", "application/json")
                .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (!response.isSuccessful) {
                    val serverMsg = json?.optString("error")?.takeIf { it.isNotBlank() }
                    throw IllegalStateException(serverMsg ?: "Payment verification failed (${response.code}).")
                }
                if (json == null) throw IllegalStateException("Invalid verification response from server.")
                RechargePaymentVerificationResult(
                    orderId = json.optString("orderId", orderId),
                    txId = json.optString("txId"),
                    status = json.optString("status", "PENDING"),
                    coinsCredited = json.optLong("coinsCredited", 0L),
                    message = json.optString("message", "Payment verification updated.")
                )
            }
        }
    }
}
