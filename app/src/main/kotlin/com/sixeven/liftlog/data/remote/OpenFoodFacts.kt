package com.sixeven.liftlog.data.remote

import com.sixeven.liftlog.domain.food.FoodItem
import com.sixeven.liftlog.domain.food.FoodSource
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Packaged foods from Open Food Facts, a free, open database. Only the
 * barcode or search words are sent; nothing about the user.
 */
@Singleton
class OpenFoodFactsClient @Inject constructor() {
    private val client = HttpClient(CIO) {
        install(HttpTimeout) {
            requestTimeoutMillis = 12_000
            connectTimeoutMillis = 8_000
        }
    }

    suspend fun product(barcode: String): FoodItem? = withContext(Dispatchers.IO) {
        val digits = barcode.filter(Char::isDigit)
        if (digits.isEmpty()) return@withContext null
        val response = client.get("$BASE/api/v2/product/$digits.json?fields=$FIELDS") {
            header(HttpHeaders.UserAgent, USER_AGENT)
        }
        if (response.status.value == 404) return@withContext null
        if (!response.status.isSuccess()) error("Open Food Facts returned ${response.status.value}")
        OpenFoodFactsParser.product(response.bodyAsText())
    }

    suspend fun search(query: String): List<FoodItem> = withContext(Dispatchers.IO) {
        val words = query.trim()
        if (words.length < 2) return@withContext emptyList()
        val response = client.get(
            "$BASE/cgi/search.pl?search_terms=${words.encodeURLParameter()}&search_simple=1&action=process&json=1&page_size=25&fields=$FIELDS"
        ) { header(HttpHeaders.UserAgent, USER_AGENT) }
        if (!response.status.isSuccess()) error("Open Food Facts returned ${response.status.value}")
        OpenFoodFactsParser.search(response.bodyAsText())
    }

    private companion object {
        const val BASE = "https://world.openfoodfacts.org"
        const val FIELDS = "code,product_name,brands,serving_size,serving_quantity,nutriments"
        const val USER_AGENT = "LiftLog/1.0 (Android fitness app)"
    }
}

/** Turns Open Food Facts JSON into foods; skips products without calories. */
object OpenFoodFactsParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun product(body: String): FoodItem? {
        val root = json.parseToJsonElement(body).jsonObject
        if (root["status"]?.jsonPrimitive?.intOrNull == 0) return null
        val product = root["product"]?.jsonObject ?: return null
        val code = root["code"]?.jsonPrimitive?.contentOrNull ?: product.string("code")
        return toFood(product, code)
    }

    fun search(body: String): List<FoodItem> {
        val root = json.parseToJsonElement(body).jsonObject
        val products = root["products"]?.jsonArray ?: return emptyList()
        return products.mapNotNull { element ->
            val product = element.jsonObject
            toFood(product, product.string("code"))
        }.distinctBy { it.key }
    }

    private fun toFood(product: JsonObject, code: String?): FoodItem? {
        val name = product.string("product_name")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val nutriments = product["nutriments"]?.jsonObject ?: return null
        val per100 = Nutrients(
            kcal = nutriments.number("energy-kcal_100g") ?: nutriments.number("energy_100g")?.div(4.184),
            protein = nutriments.number("proteins_100g"),
            carbs = nutriments.number("carbohydrates_100g"),
            fat = nutriments.number("fat_100g")
        )
        val perServing = Nutrients(
            kcal = nutriments.number("energy-kcal_serving"),
            protein = nutriments.number("proteins_serving"),
            carbs = nutriments.number("carbohydrates_serving"),
            fat = nutriments.number("fat_serving")
        )
        val servingSize = product.string("serving_size")?.trim()?.takeIf { it.isNotEmpty() }
        val servingGrams = product.number("serving_quantity")?.takeIf { it > 0 }
        // Prefer a real serving; otherwise scale per-100 g values to it, or use 100 g.
        val (label, values) = when {
            servingSize != null && perServing.kcal != null -> servingSize to perServing
            servingSize != null && servingGrams != null && per100.kcal != null ->
                servingSize to per100.scaled(servingGrams / 100)
            per100.kcal != null -> "100 g" to per100
            else -> return null
        }
        val kcal = values.kcal ?: return null
        if (kcal < 0 || kcal > 5000) return null
        return FoodItem(
            key = "off:" + (code?.takeIf { it.isNotBlank() } ?: name.lowercase()),
            name = name,
            brand = product.string("brands")?.split(',')?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() },
            servingLabel = label,
            kcal = round1(kcal),
            proteinG = round1(values.protein ?: 0.0),
            carbsG = round1(values.carbs ?: 0.0),
            fatG = round1(values.fat ?: 0.0),
            source = FoodSource.OPEN_FOOD_FACTS
        )
    }

    private data class Nutrients(val kcal: Double?, val protein: Double?, val carbs: Double?, val fat: Double?) {
        fun scaled(factor: Double) = Nutrients(kcal?.times(factor), protein?.times(factor), carbs?.times(factor), fat?.times(factor))
    }

    private fun JsonObject.string(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull

    private fun JsonObject.number(key: String): Double? =
        this[key]?.jsonPrimitive?.let { it.doubleOrNull ?: it.contentOrNull?.replace(',', '.')?.toDoubleOrNull() }
            ?.takeIf { it.isFinite() }

    private fun round1(value: Double) = (value * 10).roundToInt() / 10.0
}
