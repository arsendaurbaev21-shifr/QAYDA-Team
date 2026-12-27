package kz.sapar

import com.google.gson.Gson
import com.google.gson.JsonObject
import org.junit.Assert.*
import org.junit.Test

class NetworkTest {
    private val dto = CountryDto(" kz ", mapOf("common" to "Kazakhstan"),
        listOf(null, " Astana ", ""), mapOf("KZT" to mapOf("name" to "tenge")),
        mapOf("kaz" to "Kazakh"), "Asia")
    private val country = dto.toEntity(mapOf("KZ" to listOf("Қазақстан")))!!

    @Test fun mapsCatalog() {
        assertEquals("KZ", country.code)
        assertEquals("Қазақстан", country.title)
        assertEquals("Astana", country.capital)
        assertEquals("KZT · tenge", country.currency)
        assertEquals("Kazakh", country.languages)
    }

    @Test fun rejectsInvalidRows() {
        assertNull(dto.copy(cca2 = null).toEntity())
        assertNull(dto.copy(cca2 = "123").toEntity())
        assertNull(dto.copy(name = mapOf("common" to " ")).toEntity())
    }

    @Test fun missingFieldsAreSafe() {
        val row = Gson().fromJson("""{"cca2":"KZ","name":{"common":"Kazakhstan"}}""",
            CountryDto::class.java).toEntity()!!
        assertEquals("", row.capital)
        assertEquals("", row.currency)
        assertEquals("", row.languages)
    }

    @Test fun checksTimeouts() {
        val client = networkClient()
        assertEquals(15000, client.callTimeoutMillis())
        assertEquals(15000, client.connectTimeoutMillis())
        assertEquals(15000, client.readTimeoutMillis())
        assertEquals(15000, client.writeTimeoutMillis())
    }

    private fun response(code: String) = Gson().fromJson(
        """{"data":{"objects":[{"codes":{"alpha_2":"$code"},"region":" ","capitals":[],"currencies":null}]}}""",
        JsonObject::class.java)

    @Test fun preservesCachedFields() {
        assertEquals(country, country.fromLive(response("KZ")))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsWrongCountry() { country.fromLive(response("FR")) }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptyResponse() { country.fromLive(JsonObject()) }
}
