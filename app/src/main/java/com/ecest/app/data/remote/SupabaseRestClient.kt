package com.ecest.app.data.remote

import com.ecest.app.BuildConfig
import com.ecest.app.data.model.Product
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightweight HTTPS-only Supabase PostgREST client.
 * Reads credentials strictly from BuildConfig (populated from local.properties).
 * Falls back safely when keys are absent or offline.
 */
class SupabaseRestClient(
    private val baseUrl: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/'),
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()
) {

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") && anonKey.isNotBlank()

    fun fetchProducts(): Result<List<Product>> {
        if (!isConfigured) {
            return Result.failure(IllegalStateException("Supabase not configured; using mock store."))
        }
        return runCatching {
            val endpoint = URL("$baseUrl/rest/v1/products?select=*&order=id.asc")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("apikey", anonKey)
                setRequestProperty("Authorization", "Bearer $anonKey")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("Supabase HTTP $code")
                }
                val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                parseProductsJson(body)
            } finally {
                conn.disconnect()
            }
        }
    }

    fun upsertProduct(product: Product): Result<Unit> {
        if (!isConfigured) {
            return Result.failure(IllegalStateException("Supabase not configured."))
        }
        return runCatching {
            val endpoint = URL("$baseUrl/rest/v1/products")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = 5000
                doOutput = true
                setRequestProperty("apikey", anonKey)
                setRequestProperty("Authorization", "Bearer $anonKey")
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Prefer", "resolution=merge-duplicates")
            }
            val payload = JSONObject().apply {
                put("id", product.id)
                put("store_id", product.storeId)
                put("name", product.name)
                put("category", product.category)
                put("description", product.description)
                put("price", product.price)
                put("stock", product.stock)
                put("rating", product.rating)
                put("sold_count", product.soldCount)
                put("image_url", product.imageUrl)
            }
            try {
                OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("Supabase upsert HTTP $code")
                }
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun parseProductsJson(json: String): List<Product> {
        val array = JSONArray(json)
        val result = mutableListOf<Product>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            result.add(
                Product(
                    id = obj.getString("id"),
                    storeId = obj.getString("store_id"),
                    name = obj.getString("name"),
                    category = obj.getString("category"),
                    description = obj.optString("description", ""),
                    price = obj.getDouble("price"),
                    stock = obj.getInt("stock"),
                    rating = obj.optDouble("rating", 4.8),
                    soldCount = obj.optInt("sold_count", 0),
                    imageUrl = obj.optString("image_url", "")
                )
            )
        }
        return result
    }
}
