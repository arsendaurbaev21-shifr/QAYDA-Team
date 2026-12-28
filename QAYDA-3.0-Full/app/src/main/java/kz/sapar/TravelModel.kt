package kz.sapar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.text.Collator
import java.util.Locale
import java.io.IOException
import java.io.InterruptedIOException

// ViewModel экран мен дереккөздер арасындағы байланысты басқарады.
class TravelModel(app: Application) : AndroidViewModel(app) {
    // Билет пен қонақүй броньдары барлық экранға ортақ.
    internal val bookings = BookingStore(app)
    // Телефондағы sapar.db файлын ашамыз.
    val settings = Preferences(app)
    private val db = Room.databaseBuilder(app, AppDatabase::class.java, "sapar.db")
        .addMigrations(ADD_PLANNER).build()
    // DAO — кестелерді оқуға және өзгертуге арналған әдістер жинағы.
    val dao = db.dao()
    // Осы объект арқылы catalog() және live() сұраныстарын шақырамыз.
    private val api = createApi()
    // Елдерді қазақ әліпбиімен сұрыптаймыз.
    val countries = dao.countries().map { list ->
        // Collator атауларды қазақ әліпбиінің ретімен салыстырады.
        val order = Collator.getInstance(Locale.forLanguageTag("kk"))
        list.sortedWith { a, b -> order.compare(a.title, b.title) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    // StateFlow сақталған елдердің соңғы тізімін ұстайды.
    val saved = dao.saved().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    // Кестелердің біреуі өзгерсе, combine статистиканы қайта есептейді.
    val dashboard = combine(countries, saved, dao.allTasks()) { list, codes, tasks ->
        summarize(list, codes, tasks)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Summary(emptyList()))

    // Шығын немесе жоспар өзгерсе, экран жаңа тізімді алады.
    val plans = dao.plans().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val expenses = dao.expenses().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    // Жоспарды корутинада сақтаймыз. ViewModel жойылғанда осы жұмыс та тоқтатылады.
    fun schedule(plan: Plan) = viewModelScope.launch {
        dao.schedule(plan)
        val app = getApplication<Application>()
        // Күні өзгерген сапардың бұрын қосылған еске салғышын қайта жоспарлаймыз.
        if (alarms(app).contains(plan.code)) updateAlarm(app,plan.code,plan.start)
    }
    fun spend(expense: Expense) = viewModelScope.launch { dao.spend(expense) }
    fun erase(expense: Expense) = viewModelScope.launch { dao.removeExpense(expense) }

    // Жүктеу жүріп жатқанын экранға хабарлаймыз.
    val loading = MutableStateFlow(false)
    // Экран осы мәнді бақылап, жаңарту нәтижесін немесе қатені көрсетеді.
    val message = MutableStateFlow("")

    // APK ішіндегі файлды мәтін ретінде оқимыз.
    private fun asset(name: String) = getApplication<Application>().assets.open(name)
        .bufferedReader().use { it.readText() }

    // Сөздікті алғаш қажет болғанда бір рет жүктейміз.
    private val names by lazy {
        // Gson атаулар файлын ел коды бойынша іздеуге ыңғайлы сөздікке айналдырады.
        Gson().fromJson<Map<String, List<String>>>(asset("names.json"),
            object : TypeToken<Map<String, List<String>>>() {}.type)
    }

    // Іске қосқанда желіні күтпей жергілікті каталогты ашамыз.
    init { refresh(localOnly = true) }

    // country берілмесе, каталог жаңарады. localOnly қосылса, желіге шықпаймыз.
    fun refresh(country: Country? = null, key: String = "", localOnly: Boolean = false) {
        // Екінші сұраудың қатар басталуын тоқтатамыз.
        // compareAndSet бос күйді бірден жүктеу күйіне ауыстырады. Жүктеу басталып қойса, функциядан шығамыз.
        if (!loading.compareAndSet(false, true)) return
        message.value = ""
        // Файл мен желі жұмысын негізгі ағыннан бөлек орындаймыз.
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Алғашқы іске қосуда каталогты APK ішінен аламыз.
                if (dao.countries().first().isEmpty()) {
                    // Room бос болғанда ғана телефондағы countries.json файлын Record массивіне оқимыз.
                    val local = Gson().fromJson(asset("countries.json"), Array<Record>::class.java)
                    // country() әр жазбаны тексереді. mapNotNull тек жарамды елдерді базаға өткізеді.
                    dao.cache(local.mapNotNull { it.country(names) })
                }
                // Каталогты бірден ашамыз. Желі сұрауын жаңарту батырмасы іске қосады.
                if (localOnly) return@launch
                if (country == null) {
                    // mapNotNull жарамсыз жазбаларды өткізіп жібереді.
                    // catalog() желіден тізімді алады. Әр елге сөздіктегі аударманы қосамыз.
                    val rows = api.catalog().mapNotNull { it.country(names) }
                    // Бос жауап келсе, бұрынғы көшірмені сақтаймыз.
                    require(rows.isNotEmpty())
                    // Тексеруден өткен елдерді Room-ға жазамыз. Flow экранға жаңарған тізімді береді.
                    dao.cache(rows)
                } else {
                    // v5 сұрауына кілтті Authorization арқылы береміз.
                    val json = api.live(country.code, "Bearer " + key.trim())
                    // Демо жауапта басқа ел болуы мүмкін. Оны базаға жазбаймыз.
                    if (json.getAsJsonObject("data").has("_demo")) {
                        message.value = "REST Countries v5 · Демо байланыс сәтті. Деректер өзгермеді."
                        return@launch
                    }
                    // fromLive кодты тексереді. Содан кейін тек таңдалған елдің жолын жаңартамыз.
                    dao.cache(listOf(country.fromLive(json)))
                    message.value = "REST Countries v5 · Жаңартылды"
                }
            } catch (e: CancellationException) {
                // Корутина тоқтатылса, қатені әрі қарай жібереміз.
                throw e
            } catch (e: InterruptedIOException) {
                // Оқу үзілсе немесе уақыт шегі асса, бұрынғы деректі өшірмейміз.
                message.value = "Күту уақыты аяқталды. Көшірме ашылды."
            } catch (e: retrofit2.HttpException) {
                // HTTP қатесінде сервердің жауап кодын көрсетеміз. Мысалы, 404.
                message.value = "Сервер қатесі ${e.code()}. Сақталған дерек көрсетілді."
            } catch (e: IOException) {
                // Желіге қосыла алмасақ, экран Room-дағы деректі көрсетуді жалғастырады.
                message.value = "Желі қолжетімсіз. Офлайн режим."
            } catch (e: Exception) {
                message.value = "Деректі жаңарту мүмкін болмады."
            } finally {
                // Сұрау аяқталғанда жүктеу жолағын жасырамыз.
                // finally сәтті жауаптан кейін де, қате болғанда да орындалады.
                loading.value = false
            }
        }
    }

    // Бетбелгіні қайта басқанда елді сапарлардан аламыз.
    fun toggle(code: String) = viewModelScope.launch {
        if (code in saved.value) {
            dao.remove(Trip(code))
            updateAlarm(getApplication<Application>(),code,"")
        } else dao.save(Trip(code))
    }

    // Қосу, түзету және жоюды корутинада орындаймыз.
    fun add(items: List<Task>) = viewModelScope.launch { dao.add(items) }
    fun edit(item: Task) = viewModelScope.launch { dao.update(item) }
    fun delete(item: Task) = viewModelScope.launch { dao.delete(item) }

    // ViewModel жойылғанда базаны жабамыз.
    override fun onCleared() { db.close() }
}
