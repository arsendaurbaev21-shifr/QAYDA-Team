package kz.sapar

// Саяхатқа арналған алты дайын тармақ.
val packing = listOf("Паспорт мерзімін тексеру", "Виза талаптарын тексеру",
    "Саяхат сақтандыруы", "Билет", "Қонақүй броні", "Қуаттағыш")

// Бұрын қосылған атауларды қайталамаймыз.
fun missingTasks(code: String, tasks: List<Task>) = packing
    .filter { title -> tasks.none { it.code == code && it.label.equals(title, true) } }
    .map { Task(code, it) }

// Дайын тармақтар санын жалпы санға бөліп, үлесті табамыз.
fun progress(tasks: List<Task>): Float =
    // Орындалған тапсырмалардың үлесін 0 мен 1 аралығында қайтарамыз. Мысалы, 2/4 = 0,5.
    if (tasks.isEmpty()) 0f else tasks.count { it.done }.toFloat() / tasks.size

// Аймақ пен іздеу мәтінін бірге тексереміз.
fun Country.matches(input: String, filter: String) =
    (filter.isEmpty() || region == filter) &&
        "$title $aliases $capital".contains(input.trim(), ignoreCase = true)

// Екі әріпті ел кодын ту эмодзиіне айналдырамыз.
fun Country.flag() = code.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
