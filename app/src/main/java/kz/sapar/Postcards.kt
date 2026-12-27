package kz.sapar

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.net.Uri

// Иллюстрациялар APK ішінде. Интернет болмаса да ашылады.
private val covers = linkedMapOf("JP" to R.drawable.jp_photo, "TR" to R.drawable.tr_photo, "FR" to R.drawable.fr_photo)

@Composable
fun Featured(all: List<Country>, open: (String) -> Unit) {
    val picks = covers.keys.mapNotNull { id -> all.find { it.code == id } }
    if (picks.isEmpty()) return
    val pager = rememberPagerState(pageCount = { picks.size })
    Column {
        HorizontalPager(state = pager, pageSpacing = 12.dp) { index ->
            val country = picks[index]
            Box(Modifier.fillMaxWidth().clip(Round).clickable { open(country.code) }) {
                Destination(country, true)
            }
        }
        // Ұзын белгі қазір көрсетілген карточканы білдіреді.
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.Center) {
            repeat(picks.size) { i ->
                val active = pager.currentPage == i
                Box(Modifier.padding(horizontal = 3.dp).height(6.dp).width(if (active) 22.dp else 6.dp)
                    .clip(Round).background(if (active) Violet else Color(0xFFCFCEE3)))
            }
        }
    }
}

@Composable
fun Destination(country: Country, featured: Boolean = false) {
    val art = covers[country.code]
    if (art == null) {
        Banner(country.title, country.flag() + "  " + (regions[country.region] ?: country.region))
        return
    }
    Box(Modifier.fillMaxWidth().clip(Round).background(Pine)) {
        Image(painterResource(art), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
            listOf(Color(0xEA171336), Color(0x871B1845), Color.Transparent))))
        Column(Modifier.fillMaxWidth().heightIn(min = 196.dp).padding(19.dp),
            verticalArrangement = Arrangement.Center) {
            Text(if (featured) "САЯХАТ ИДЕЯСЫ" else "САПАР БАҒЫТЫ", color = Color.White,
                fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
            Text(country.title, color = Color.White, fontSize = 31.sp, lineHeight = 37.sp,
                fontWeight = FontWeight.Black, modifier = Modifier.padding(vertical = 5.dp))
            Text((when(country.code) { "JP" -> "Киото"; "TR" -> "Ыстанбұл"; else -> country.capital }) + "  ·  " + (regions[country.region] ?: country.region), color = Color.White)
            if (featured) Row(Modifier.padding(top = 14.dp).clip(Round).background(Color.White)
                .padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Зерттеу", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Pine)
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.padding(start = 7.dp).size(16.dp), tint = Pine)
            }
        }
    }
}

// Ел астанасын сыртқы картадан ашамыз. Координатқа рұқсат қажет емес.
@Composable
fun MapButton(country: Country) {
    val context = LocalContext.current
    val query = Uri.encode(country.capital.ifBlank { country.title } + ", " + country.title)
    OutlinedButton({
        val url = Uri.parse("https://www.google.com/maps/search/?api=1&query=$query")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, url))
        } catch (_: android.content.ActivityNotFoundException) {
            android.widget.Toast.makeText(context, "Картаға браузер қажет", android.widget.Toast.LENGTH_SHORT).show()
        }
    }, Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.Map, null)
        Text("  Картадан көру")
    }
}
