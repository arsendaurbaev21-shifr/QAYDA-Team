package kz.sapar

import androidx.room.Entity
import androidx.room.PrimaryKey

// QAYDA 3.0 үлгісіндегі Country кестесі. Room елді екі әріпті кодымен таниды.
@Entity
data class Country(
    @PrimaryKey val code: String,
    val title: String, val aliases: String, val capital: String,
    val currency: String, val languages: String, val region: String
)

// API-да кейбір елдердің астанасы немесе валютасы болмауы мүмкін.
data class CountryDto(
    val cca2: String?,
    val name: Map<String, Any?>?,
    val capital: List<String?>?,
    val currencies: Map<String, Map<String, String?>?>?,
    val languages: Map<String, String?>?,
    val region: String?
) {
    fun toEntity(names: Map<String, List<String>> = emptyMap()): Country? {
        // Коды немесе атауы жоқ жазбаны өткіземіз, қалған елдер өңделе береді.
        val code = cca2?.trim()?.uppercase()?.takeIf { it.matches(Regex("[A-Z]{2}")) }
            ?: return null
        val english = (name?.get("common") as? String).clean() ?: return null
        val localized = names[code]
        val money = currencies.orEmpty().mapNotNull { (iso, info) ->
            listOfNotNull(iso.clean(), info?.get("name").clean())
                .joinToString(" · ").clean()
        }
        return Country(
            code = code,
            title = localized?.firstOrNull().clean() ?: english,
            aliases = listOfNotNull(english, localized?.getOrNull(1).clean(), code).joinToString(" "),
            capital = capital.orEmpty().mapNotNull { it.clean() }.joinToString(),
            currency = money.joinToString(),
            languages = languages.orEmpty().values.mapNotNull { it.clean() }.joinToString(),
            region = region.clean().orEmpty()
        )
    }

    // Архивтегі TravelModel осы атаумен жергілікті JSON-ды да оқиды.
    fun country(names: Map<String, List<String>>) = toEntity(names)
}

typealias Record = CountryDto

internal fun String?.clean(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
