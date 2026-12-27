package kz.sapar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage

@Composable
fun CountriesScreen(viewModel: TravelViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text("Елдерді ашыңыз", style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp, bottom = 12.dp))
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::updateQuery,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Ел немесе астана іздеу") },
            singleLine = true
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.selectedRegion == TravelUiState.ALL_REGIONS,
                        onClick = { viewModel.selectRegion(TravelUiState.ALL_REGIONS) },
                        label = { Text(TravelUiState.ALL_REGIONS) }
                    )
                    state.regions.forEach { region ->
                        FilterChip(selected = state.selectedRegion == region,
                            onClick = { viewModel.selectRegion(region) }, label = { Text(region) })
                    }
                }
            }
            items(state.visibleCountries, key = Country::code) { country ->
                CountryCard(country, state.savedCodes.contains(country.code)) {
                    viewModel.showDetails(country)
                }
            }
        }
    }

    state.selectedCountry?.let { country ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDetails,
            title = { Text(country.title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CountryFlag(country.code, Modifier.fillMaxWidth())
                    Text("Астанасы: ${country.capital.ifBlank { "Белгісіз" }}")
                    Text("Аймағы: ${country.region.ifBlank { "Белгісіз" }}")
                    if (country.currency.isNotBlank()) Text("Валютасы: ${country.currency}")
                    if (country.languages.isNotBlank()) Text("Тілдері: ${country.languages}")
                }
            },
            confirmButton = { TextButton(onClick = viewModel::dismissDetails) { Text("Жабу") } }
        )
    }
}

@Composable
private fun CountryCard(country: Country, saved: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CountryFlag(country.code, Modifier.size(width = 68.dp, height = 48.dp))
            Column(Modifier.weight(1f)) {
                Text(country.title, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                Text(listOf(country.capital, country.region).filter(String::isNotBlank).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (saved) AssistChip(onClick = onClick, label = { Text("Сақталған") })
        }
    }
}

@Composable
private fun CountryFlag(code: String, modifier: Modifier = Modifier) {
    val imageUrl = "https://flagcdn.com/w320/${code.lowercase()}.png"
    AsyncImage(model = imageUrl, contentDescription = "${code.uppercase()} елінің туы",
        modifier = modifier.clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
}
