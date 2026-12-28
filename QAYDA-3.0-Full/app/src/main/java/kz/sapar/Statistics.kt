package kz.sapar

import kotlin.math.roundToInt

// Бос тізімде нөлге бөлмейміз. Барлығы белгіленгенде ғана 100% шығарамыз.
fun percent(done: Int, total: Int): Int {
    // Тізім бос болса, нөлге бөлмеу үшін бірден 0 қайтарамыз.
    if (total == 0) return 0
    if (done == total) return 100
    return (100.0 * done / total).roundToInt().coerceAtMost(99)
}

// Бір елдің чек-листі мен келесі орындалатын тапсырмасы.
data class TripProgress(val country: Country, val tasks: List<Task>) {
    val done = tasks.count { it.done }
    val total = tasks.size
    // Бос тізімді дайын деп санамаймыз. Кемінде бір тапсырма болып, бәрі орындалуы керек.
    val ready = total > 0 && done == total
    val next = tasks.firstOrNull { !it.done }?.label
}

// Барлық сақталған сапардың ортақ көрсеткіштері.
class Summary(val trips: List<TripProgress>) {
    val total = trips.sumOf { it.total }
    val done = trips.sumOf { it.done }
    val remaining = total - done
    val ready = trips.count { it.ready }
    val empty = trips.count { it.total == 0 }
    val byRegion = trips.groupingBy { it.country.region }.eachCount()
}

// Мысалы, KZ коды бар тармақтар тек Қазақстанға тіркеледі.
fun summarize(countries: List<Country>, saved: List<String>, tasks: List<Task>): Summary {
    // Тапсырмаларды ел коды бойынша топтаймыз. Әр сапардың нәтижесі бөлек есептеледі.
    val groups = tasks.groupBy { it.code }
    val trips = countries.filter { it.code in saved }.map { country ->
        TripProgress(country, groups[country.code].orEmpty())
    }
    return Summary(trips)
}
