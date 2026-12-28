package kz.sapar

// Retrofit сұрауды сипаттайды, Gson JSON жауабын Kotlin объектілеріне айналдырады.
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
// OkHttp сервермен байланысады. TimeUnit уақыттың секундпен берілгенін көрсетеді.
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import java.util.Locale
import com.google.gson.JsonObject

// REST Countries ашық репозиторийіндегі v3.1 деректерінің құрылымы
// Record — бір елдің интернеттен немесе файлдан келетін деректері (DTO).
data class Record(
    // cca2 — KZ сияқты ел коды. Атаулар Map ішінде, астаналар List ішінде. ? мәннің null болуы мүмкін екенін көрсетеді.
    val cca2: String?, val name: Map<String, Any>?, val capital: List<String>?,
    // Сыртқы Map валюта кодын, ішкі Map оның атауы мен басқа сипаттарын сақтайды.
    val currencies: Map<String, Map<String, String>>?,
    // languages тіл кодын атауымен байланыстырады, region елдің аймағын сақтайды.
    val languages: Map<String, String>?, val region: String?
) {
    // JSON жазбасын Room сақтайтын Country нысанына айналдырамыз.
    // country() объектіні дайындайды. Оны базаға TravelModel ішіндегі dao.cache() жазады.
    fun country(names: Map<String, List<String>>): Country? {
        // Коды екі әріптен тұрмаса, жазбаны өткізіп жібереміз.
        // takeIf шартқа сай кодты қалдырады. [A-Z]{2} дәл екі бас әріпті білдіреді.
        val code = cca2?.takeIf { it.matches(Regex("[A-Z]{2}")) } ?: return null
        // as? String атауды қауіпсіз оқиды. Атауы жоқ не типі қате болса, ?: return null осы жазбаны өткізеді.
        val en = name?.get("common") as? String ?: return null
        // Елдің қазақша және орысша атауларын табамыз.
        // Мысалы, KZ коды бойынша сөздіктен «Қазақстан» және «Казахстан» атауларын аламыз.
        val localized = names[code]
        // firstOrNull бірінші аударманы алады. Аударма жоқ болса, ағылшынша атау қалады.
        return Country(code, localized?.firstOrNull() ?: en,
            // Іздеу үшін ағылшынша атауды, екінші аударманы және ел кодын бір мәтінге жинаймыз.
            "$en ${localized?.getOrNull(1).orEmpty()} $code",
            // orEmpty null орнына бос тізім береді. joinToString астаналарды үтірмен біріктіреді.
            capital.orEmpty().joinToString(),
            // map әр валютаны «код · атау» түріне келтіреді. Мысалы, KZT · tenge.
            currencies.orEmpty().map { (iso, info) -> "$iso · ${info["name"].orEmpty()}" }.joinToString(),
            // values тілдердің атауларын алады. Аймақ жоқ болса, бос мәтін жазылады.
            languages.orEmpty().values.joinToString(), region.orEmpty())
    }
}

// Интерфейсте екі сұраныс бар. catalog барлық елді, live бір елді алады.
interface CountryApi {
    // Ашық JSON каталогын кілтсіз жүктейміз.
    @GET("https://raw.githubusercontent.com/restcountries/restcountries/master/src/main/resources/countriesV3.1.json")
    // suspend жауапты күткенде корутинаны кідірте алады. Retrofit күту кезінде UI ағынын бөгемейді.
    suspend fun catalog(): List<Record>

    // Бір елді жаңарту үшін код пен API кілтін жібереміз.
    // response_fields бір ел үшін серверден қандай өрістер керегін көрсетеді.
    @GET("countries/v5/code/{code}?response_fields=names.common,codes.alpha_2,capitals,currencies,region")
    // @Path {code} орнына ел кодын қояды. @Header кілтті Authorization тақырыбына қосады.
    suspend fun live(@Path("code") code: String, @Header("Authorization") bearer: String): JsonObject
}

// Retrofit сұрау жібереді, Gson жауапты Kotlin нысанына айналдырады.
fun createApi(): CountryApi {
    // Сұрау 18 секундтан асса, күтуді тоқтатамыз.
    // callTimeout бір сұраудың толық уақытын шектейді. Уақыт асса, TravelModel қатені өңдейді.
    val client = OkHttpClient.Builder().callTimeout(18, TimeUnit.SECONDS).build()
    // baseUrl live сұранысына қолданылады. catalog толық мекенжайды өзі көрсетеді.
    return Retrofit.Builder().baseUrl("https://api.restcountries.com/")
        // client желі баптауларын қосады. Конвертер жауапты функцияда көрсетілген типке айналдырады.
        .client(client).addConverterFactory(GsonConverterFactory.create())
        // build Retrofit жасайды, create интерфейстегі әдістерді шақыруға дайын объект береді.
        .build().create(CountryApi::class.java)
}

// v5 бір елді жаңартады. Қолданушының атаулары мен тілдер кестесі сақталады.
fun Country.fromLive(response: JsonObject): Country {
    // JSON ішіндегі data → objects тізімінен бірінші елді оқимыз.
    val row = response.getAsJsonObject("data").getAsJsonArray("objects").first().asJsonObject
    // Басқа елдің жауабын сақтамаймыз.
    // require кодтар сәйкес келмесе қатемен тоқтайды. Сол себепті қате ел базаға жазылмайды.
    require(row["codes"].asJsonObject["alpha_2"].asString == code)
    // Әр астананың name өрісін алып, атауларды бір жолға жинаймыз.
    val capitals = row.getAsJsonArray("capitals")?.joinToString { it.asJsonObject["name"].asString }
    // v5 жауабында валюталар тізіммен келеді. Әрқайсысының коды мен атауын аламыз.
    val money = row.getAsJsonArray("currencies")?.joinToString {
        val item = it.asJsonObject
        item["code"].asString + " · " + item["name"].asString
    }
    // Жауапта өріс болмаса, бұрынғы мәнін қалдырамыз.
    // copy өзгерген өрістермен жаңа Country жасайды. Елдің коды, атауы мен тілдері сақталады.
    return copy(capital = capitals ?: capital, currency = money ?: currency,
        region = row["region"]?.asString ?: region)
}
