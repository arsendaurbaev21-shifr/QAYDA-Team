package kz.sapar

import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test

class SaparTest {
    private val kz = Country("KZ","Қазақстан","Kazakhstan Казахстан KZ","Astana","KZT","Kazakh","Asia")

    // Іздеуді бірнеше тілде тексереміз.
    @Test fun searchLanguages() {
        for (q in listOf("  қазаҚ ", "Казах", "astana", "KZ", "Kaza")) assertTrue(kz.matches(q, ""))
    }
    // Ел тек өз аймағында шығуы керек.
    @Test fun regionFilter() {
        assertFalse(kz.matches("", "Europe"))
        assertTrue(kz.matches("", "Asia"))
    }
    // Бос тізімнің үлесі нөлге тең.
    @Test fun emptyProgress() = assertEquals(0f, progress(emptyList()), 0f)
    // Екі тармақтың біреуі дайын болса, үлес 0.5 болады.
    @Test fun halfReady() {
        assertEquals(.5f, progress(listOf(Task("KZ","A",true),Task("KZ","B"))), .001f)
    }
    // Бір елдегі үлгі екінші елге кедергі келтірмейді.
    @Test fun templateIsRepeatable() {
        val first = missingTasks("KZ", emptyList())
        assertTrue(missingTasks("KZ",first).isEmpty())
        assertEquals(first.size, missingTasks("JP",first).size)
    }
    // Жарамсыз жазба каталогқа түспеуі керек.
    @Test fun invalidRecord() {
        assertNull(Gson().fromJson("{}", Record::class.java).country(emptyMap()))
    }
    // Желіге шықпай JSON үлгісін оқимыз.
    @Test fun parseCatalog() {
        val json = """{"cca2":"KZ","name":{"common":"Kazakhstan"},"capital":["Astana"],"languages":{"kaz":"Kazakh"}}"""
        val country = Gson().fromJson(json, Record::class.java).country(emptyMap())!!
        assertEquals("Kazakh", country.languages)
        assertEquals("", country.currency)
    }
    // v5 жауабы бұрынғы тілдер тізімін сақтауы керек.
    @Test fun parseLive() {
        val json = """{"data":{"objects":[{"codes":{"alpha_2":"KZ"},"capitals":[{"name":"Astana"}],"currencies":[{"code":"KZT","name":"Tenge"}]}]}}"""
        val result = kz.fromLive(JsonParser.parseString(json).asJsonObject)
        assertEquals("KZT · Tenge", result.currency)
        assertEquals(kz.languages, result.languages)
    }
    // Бос жауаптың қабылданбайтынын тексереміз.
    @Test(expected = NoSuchElementException::class)
    fun rejectEmptyLiveResponse() {
        kz.fromLive(JsonParser.parseString("""{"data":{"objects":[]}}""").asJsonObject)
    }
}
