package com.bharath.foodtracker.sheets

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64

data class ServiceAccountCredentials(
    val clientEmail: String,
    val privateKeyPem: String,
    val tokenUri: String,
)

fun parseServiceAccountJson(json: String): ServiceAccountCredentials {
    val obj = JSONObject(json)
    return ServiceAccountCredentials(
        clientEmail = obj.getString("client_email"),
        privateKeyPem = obj.getString("private_key"),
        tokenUri = obj.optString("token_uri", "https://oauth2.googleapis.com/token"),
    )
}

/**
 * Exchanges a service account's private key for a short-lived OAuth2 access token
 * (JWT-bearer grant, read-only Sheets scope), caching it until shortly before expiry.
 */
class ServiceAccountTokenProvider(private val credentials: ServiceAccountCredentials) {
    private var cachedToken: String? = null
    private var expiresAtMillis: Long = 0

    @Synchronized
    fun getAccessToken(): String {
        val now = System.currentTimeMillis()
        cachedToken?.let { token -> if (now < expiresAtMillis - 60_000) return token }

        val jwt = buildSignedJwt()
        val (token, expiresInSeconds) = exchangeJwtForToken(jwt)
        cachedToken = token
        expiresAtMillis = now + expiresInSeconds * 1000
        return token
    }

    private fun buildSignedJwt(): String {
        val nowSeconds = System.currentTimeMillis() / 1000
        val header = """{"alg":"RS256","typ":"JWT"}"""
        val claims = JSONObject().apply {
            put("iss", credentials.clientEmail)
            put("scope", "https://www.googleapis.com/auth/spreadsheets.readonly")
            put("aud", credentials.tokenUri)
            put("iat", nowSeconds)
            put("exp", nowSeconds + 3600)
        }.toString()

        val encoder = Base64.getUrlEncoder().withoutPadding()
        val headerEncoded = encoder.encodeToString(header.toByteArray(Charsets.UTF_8))
        val claimsEncoded = encoder.encodeToString(claims.toByteArray(Charsets.UTF_8))
        val signingInput = "$headerEncoded.$claimsEncoded"

        val signature = Signature.getInstance("SHA256withRSA").apply {
            initSign(loadPrivateKey(credentials.privateKeyPem))
            update(signingInput.toByteArray(Charsets.UTF_8))
        }.sign()

        return "$signingInput.${encoder.encodeToString(signature)}"
    }

    private fun loadPrivateKey(pem: String): PrivateKey {
        val cleaned = pem
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("\\n", "")
            .replace("\n", "")
            .replace("\r", "")
            .trim()
        val keyBytes = Base64.getDecoder().decode(cleaned)
        return KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(keyBytes))
    }

    /** Returns (access_token, expires_in_seconds). */
    private fun exchangeJwtForToken(jwt: String): Pair<String, Long> {
        val connection = (URL(credentials.tokenUri).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            connectTimeout = 15_000
            readTimeout = 15_000
        }
        val grantType = URLEncoder.encode("urn:ietf:params:oauth:grant-type:jwt-bearer", "UTF-8")
        val body = "grant_type=$grantType&assertion=${URLEncoder.encode(jwt, "UTF-8")}"
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

        val responseCode = connection.responseCode
        val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream.bufferedReader().use { it.readText() }
        if (responseCode !in 200..299) {
            error("Google token request failed ($responseCode): $responseText")
        }
        val json = JSONObject(responseText)
        return json.getString("access_token") to json.optLong("expires_in", 3600)
    }
}
