package kz.sapar

import com.google.gson.JsonObject
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface RestCountriesApi {
    // Retrofit fields параметрін URL-ге қосады. suspend жауапты күткенде UI ағынын бөгемейді.
    @GET("https://restcountries.conventus.de/v3.1/all")
    suspend fun catalog(
        @Query("fields") fields: String = "cca2,name,capital,currencies,languages,region"
    ): List<CountryDto>

    // v5 жеке серверде жұмыс істейді. Кілт тек осы сұраудың тақырыбында жіберіледі.
    @GET("countries/v5/code/{code}?response_fields=names.common,codes.alpha_2,capitals,currencies,region")
    suspend fun live(@Path("code") code: String, @Header("Authorization") bearer: String): JsonObject
}

internal fun networkClient(): OkHttpClient = OkHttpClient.Builder()
    // Қосылу, оқу, жазу және бүкіл сұрау үшін күту шегін белгілейміз.
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .writeTimeout(15, TimeUnit.SECONDS)
    .callTimeout(15, TimeUnit.SECONDS)
    .build()

fun createApi(): RestCountriesApi = Retrofit.Builder()
    .baseUrl("https://api.restcountries.com/")
    .client(networkClient())
    .addConverterFactory(GsonConverterFactory.create()) // JSON-ды Kotlin объектілеріне айналдырады.
    .build()
    .create(RestCountriesApi::class.java)

private fun JsonObject.text(key: String) = get(key)?.takeIf {
    it.isJsonPrimitive && it.asJsonPrimitive.isString
}?.asString.clean()

private fun JsonObject.rows(key: String) = get(key)?.takeIf { it.isJsonArray }
    ?.asJsonArray?.filter { it.isJsonObject }?.map { it.asJsonObject }.orEmpty()

fun Country.fromLive(response: JsonObject): Country {
    // Басқа елдің дерегі немесе бос жауап кэштегі елді өзгерте алмайды.
    val row = response["data"]?.takeIf { it.isJsonObject }?.asJsonObject
        ?.rows("objects")?.firstOrNull()
    val codes = row?.get("codes")?.takeIf { it.isJsonObject }?.asJsonObject
    require(row != null && codes?.text("alpha_2") == code) {
        "API жауабында таңдалған ел жоқ"
    }
    val capitals = row.rows("capitals").mapNotNull { it.text("name") }
    val money = row.rows("currencies").mapNotNull {
        listOfNotNull(it.text("code"), it.text("name")).joinToString(" · ").clean()
    }
    return copy(
        capital = capitals.joinToString().ifBlank { capital },
        currency = money.joinToString().ifBlank { currency },
        region = row.text("region") ?: region
    )
}
