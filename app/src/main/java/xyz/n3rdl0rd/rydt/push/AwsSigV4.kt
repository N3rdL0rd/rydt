package xyz.n3rdl0rd.rydt.push

import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Signs an AWS IoT MQTT-over-WebSocket connection URL with SigV4, following the scheme AWS IoT
 * documents for browser/device MQTT clients (the same one aws-iot-device-sdk-js uses under the
 * hood for the desktop client, and what aws-crt does natively on platforms it actually supports).
 */
object AwsSigV4 {
    private const val SERVICE = "iotdevicegateway"
    private const val ALGORITHM = "AWS4-HMAC-SHA256"

    /** Returns the query string (no leading '?') to use as the WebSocket path's query for wss://{host}/mqtt */
    fun presignWebsocketQuery(
        host: String,
        region: String,
        accessKey: String,
        secretKey: String,
        sessionToken: String? = null,
    ): String {
        val now = Date()
        val amzDate = amzDateFormat().format(now)
        val dateStamp = dateStampFormat().format(now)

        val credentialScope = "$dateStamp/$region/$SERVICE/aws4_request"

        var canonicalQuery = listOf(
            "X-Amz-Algorithm" to ALGORITHM,
            "X-Amz-Credential" to "$accessKey/$credentialScope",
            "X-Amz-Date" to amzDate,
            "X-Amz-SignedHeaders" to "host",
        ).joinToString("&") { (k, v) -> "${encode(k)}=${encode(v)}" }

        if (!sessionToken.isNullOrBlank()) {
            canonicalQuery += "&X-Amz-Security-Token=${encode(sessionToken)}"
        }

        val canonicalHeaders = "host:$host\n"
        val payloadHash = sha256Hex("")

        val canonicalRequest = listOf(
            "GET",
            "/mqtt",
            canonicalQuery,
            canonicalHeaders,
            "host",
            payloadHash,
        ).joinToString("\n")

        val stringToSign = listOf(
            ALGORITHM,
            amzDate,
            credentialScope,
            sha256Hex(canonicalRequest),
        ).joinToString("\n")

        val signingKey = deriveSigningKey(secretKey, dateStamp, region, SERVICE)
        val signature = hmacHex(signingKey, stringToSign)

        return "$canonicalQuery&X-Amz-Signature=$signature"
    }

    private fun deriveSigningKey(secretKey: String, dateStamp: String, region: String, service: String): ByteArray {
        val kDate = hmac("AWS4$secretKey".toByteArray(Charsets.UTF_8), dateStamp)
        val kRegion = hmac(kDate, region)
        val kService = hmac(kRegion, service)
        return hmac(kService, "aws4_request")
    }

    private fun hmac(key: ByteArray, data: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data.toByteArray(Charsets.UTF_8))
    }

    private fun hmacHex(key: ByteArray, data: String): String = hmac(key, data).joinToString("") { "%02x".format(it) }

    private fun sha256Hex(data: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(data.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun amzDateFormat() = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    private fun dateStampFormat() = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
}
