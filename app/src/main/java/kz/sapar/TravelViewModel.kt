package kz.sapar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Барлық ел экранына ортақ көрініс күйі. */
data class TravelUiState(
    val countries: List<Country> = emptyList(),
    val query: String = "",
    val regions: List<String> = emptyList(),
    val selectedRegion: String = ALL_REGIONS,
    val selectedCountry: Country? = null,
    val savedCodes: Set<String> = emptySet()
) {
    val visibleCountries: List<Country>
        get() = countries.filter { country ->
            val matchesRegion = selectedRegion == ALL_REGIONS || country.region == selectedRegion
            val needle = query.trim()
            val matchesQuery = needle.isEmpty() || country.title.contains(needle, true) ||
                country.aliases.contains(needle, true) || country.capital.contains(needle, true)
            matchesRegion && matchesQuery
        }

    companion object {
        const val ALL_REGIONS = "Барлық аймақ"
    }
}

/** CountryRepository ағындарын біріктіріп, экранға lifecycle-мен басқарылатын күй береді. */
class TravelViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = CountryRepository(TravelDatabase.getInstance(app).dao())
    private val query = MutableStateFlow("")
    private val selectedRegion = MutableStateFlow(TravelUiState.ALL_REGIONS)
    private val selectedCountry = MutableStateFlow<Country?>(null)

    val uiState: StateFlow<TravelUiState> = combine(
        repository.countries,
        repository.saved,
        query,
        selectedRegion,
        selectedCountry
    ) { countries, saved, search, region, selected ->
        val regions = countries.map { it.region }.filter(String::isNotBlank).distinct().sorted()
        TravelUiState(
            countries = countries,
            query = search,
            regions = regions,
            selectedRegion = region,
            selectedCountry = selected?.let { chosen -> countries.firstOrNull { it.code == chosen.code } },
            savedCodes = saved.toSet()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TravelUiState())

    fun updateQuery(value: String) { query.value = value }
    fun selectRegion(region: String) { selectedRegion.value = region }
    fun showDetails(country: Country) { selectedCountry.value = country }
    fun dismissDetails() { selectedCountry.value = null }
}
