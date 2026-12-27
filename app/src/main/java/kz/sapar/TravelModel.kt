package kz.sapar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.text.Collator
import java.util.Locale
import java.io.IOException
import java.io.InterruptedIOException

// ViewModel экран мен дереккөздер арасындағы байланысты басқарады.
open class TravelModel(app: Application) : AndroidViewModel(app) {
    val settings = Preferences(app)
    val dao = TravelDatabase.getInstance(app).dao()
    val repository = CountryRepository(dao)
    private val api = createApi()
    // Елдерді қазақ әліпбиімен сұрыптаймыз.
    val countries = repository.countries.map { list ->
        val order = Collator.getInstance(Locale.forLanguageTag("kk"))
        list.sortedWith { a, b -> order.compare(a.title, b.title) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    // StateFlow сақталған елдердің соңғы тізімін ұстайды.
    val saved = repository.saved.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    // Кестелердің біреуі өзгерсе, combine статистиканы қайта есептейді.
    val dashboard = combine(countries, saved, dao.allTasks()) { list, codes, tasks ->
        summarize(list, codes, tasks)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Summary(emptyList()))

    // Шығын немесе жоспар өзгерсе, экран жаңа тізімді алады.
    val plans = dao.plans().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val expenses = dao.expenses().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    fun schedule(plan: Plan) = viewModelScope.launch {
        dao.schedule(plan)
        val app = getApplication<Application>()
        if (alarms(app).contains(plan.code)) updateAlarm(app,plan.code,plan.start)
    }
    fun spend(expense: Expense) = viewModelScope.launch { dao.spend(expense) }
    fun erase(expense: Expense) = viewModelScope.launch { dao.removeExpense(expense) }

    // Жүктеу жүріп жатқанын экранға хабарлаймыз.
    val loading = MutableStateFlow(false)
    val message = MutableStateFlow("")

    // APK ішіндегі файлды мәтін ретінде оқимыз.
    private fun asset(name: String) = getApplication<Application>().assets.open(name)
        .bufferedReader().use { it.readText() }

    // Сөздікті алғаш қажет болғанда бір рет жүктейміз.
    private val names by lazy {
        Gson().fromJson<Map<String, List<String>>>(asset("names.json"),
            object : TypeToken<Map<String, List<String>>>() {}.type)
    }

    // Іске қосқанда желіні күтпей жергілікті каталогты ашамыз.
    init { refresh(localOnly = true) }

    fun refresh(country: Country? = null, key: String = "", localOnly: Boolean = false) {
        // Екінші сұраудың қатар басталуын тоқтатамыз.
        if (!loading.compareAndSet(false, true)) return
        message.value = ""
        // Файл мен желі жұмысын негізгі ағыннан бөлек орындаймыз.
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Алғашқы іске қосуда каталогты APK ішінен аламыз.
                repository.seedIfEmpty {
                    val local = Gson().fromJson(asset("countries.json"), Array<Record>::class.java)
                    local.mapNotNull { it.country(names) }
                }
                // Каталогты бірден ашамыз. Желі сұрауын жаңарту батырмасы іске қосады.
                if (localOnly) return@launch
                if (country == null) {
                    // mapNotNull жарамсыз жазбаларды өткізіп жібереді.
                    val result = repository.refresh { api.catalog().mapNotNull { it.country(names) } }
                    message.value = when (result) {
                        RefreshResult.UPDATED -> "Каталог жаңартылды"
                        RefreshResult.EMPTY_RESPONSE -> "Жауап бос. Көшірме сақталды."
                        RefreshResult.TIMEOUT -> "Күту уақыты аяқталды. Көшірме ашылды."
                        RefreshResult.NETWORK_ERROR -> "Желі қолжетімсіз. Офлайн режим."
                    }
                } else {
                    // v5 сұрауына кілтті Authorization арқылы береміз.
                    val json = api.live(country.code, "Bearer " + key.trim())
                    // Демо жауапта басқа ел болуы мүмкін. Оны базаға жазбаймыз.
                    if (json.getAsJsonObject("data").has("_demo")) {
                        message.value = "REST Countries v5 · Демо байланыс сәтті. Деректер өзгермеді."
                        return@launch
                    }
                    dao.cache(listOf(country.fromLive(json)))
                    message.value = "REST Countries v5 · Жаңартылды"
                }
            } catch (e: CancellationException) {
                // Корутина тоқтатылса, қатені әрі қарай жібереміз.
                throw e
            } catch (e: InterruptedIOException) {
                message.value = "Күту уақыты аяқталды. Көшірме ашылды."
            } catch (e: retrofit2.HttpException) {
                message.value = "Сервер қатесі ${e.code()}. Сақталған дерек көрсетілді."
            } catch (e: IOException) {
                message.value = "Желі қолжетімсіз. Офлайн режим."
            } catch (e: Exception) {
                message.value = "Деректі жаңарту мүмкін болмады."
            } finally {
                // Сұрау аяқталғанда жүктеу жолағын жасырамыз.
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

}
