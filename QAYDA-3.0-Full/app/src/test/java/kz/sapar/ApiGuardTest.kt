package kz.sapar

import com.google.gson.JsonParser
import org.junit.Test

class ApiGuardTest {
    // CA жауабы KZ жазбасын ауыстырмауы керек.
    @Test(expected = IllegalArgumentException::class)
    fun rejectWrongCountry() {
        val country = Country("KZ","Қазақстан","","Astana","","","Asia")
        val json = """{"data":{"objects":[{"codes":{"alpha_2":"CA"}}]}}"""
        country.fromLive(JsonParser.parseString(json).asJsonObject)
    }
}
