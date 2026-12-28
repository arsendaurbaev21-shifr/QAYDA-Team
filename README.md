<img src="QAYDA-3.0-Full/brand/QAYDA.png" width="88" alt="QAYDA логотипі">

# QAYDA — елдер анықтамалығы және сапарға дайындық

**Астана Халықаралық Университеті · №1 жоба · Android**

QAYDA арқылы саяхатшы 250 ел мен аумақтың ішінен бағыт таңдайды, астанасын, тілдерін, валютасын және визалық анықтамасын қарайды. Қолданба әр сапардың күнін, бюджетін, шығынын және дайындық тізімін телефонға сақтайды.

**[Full нұсқасын ашу](QAYDA-3.0-Full/) · [Топтық код](app/src/main/java/kz/sapar/) · [Тесттер](#tests) · [Коммиттер тарихы](https://github.com/arsendaurbaev21-shifr/QAYDA-Team/commits/main/)**

## Қай жобаны ашу керек?

Репозиторийде екі дербес Gradle жобасы бар. Толық нұсқаны көрсету үшін Android Studio ішінен **File → Open → QAYDA-Team → QAYDA-3.0-Full** папкасын таңдаңыз.

| Нұсқа | Android Studio-да ашылатын папка | Мақсаты | JUnit |
|---|---|---|---|
| [QAYDA 3.0 Full](QAYDA-3.0-Full/) | `QAYDA-Team/QAYDA-3.0-Full` | Рейстер, қонақүйлер, уақытша бронь және демо төлем | 31/31 |
| [QAYDA Team](app/) | `QAYDA-Team` | Төрт студенттің біріктірілген жұмысы және жеке модульдерін қорғау | 30/30 |

Екі нұсқаның да Android идентификаторы `kz.sapar`. Бір эмуляторға кезекпен орнатқанда бір нұсқа екіншісін жаңартуы мүмкін. Тәуелсіз салыстыру үшін екі эмулятор қолданыңыз.

## Қолданба экрандары

| Басты бет · Team | Демо рейстер · Full интерфейсі | Қонақүй · Full интерфейсі | Талдау · Team |
|:---:|:---:|:---:|:---:|
| <img src="docs/screens/QAYDA-home.png" width="195" alt="Басты беттегі алты қызмет"> | <img src="docs/screens/routes.png" width="195" alt="Анкараға демо рейстер"> | <img src="docs/screens/rooms.png" width="195" alt="Қонақүйдің үш түнге есептелген бағасы"> | <img src="docs/screens/QAYDA-dashboard.png" width="195" alt="Алты тапсырманың біреуі орындалған"> |

Ортадағы екі сурет эмулятордағы демо интерфейсті көрсетеді. Бағалар мен рейстер оқу мақсатында берілген.

## Қорғауда көрсетілетін сценарий

1. **Бағыт таңдау.** Ел атауын не астанасын іздеңіз. Мысалы, `Astana` деп жазсаңыз, Қазақстан шығады. Аймақ сүзгісі нәтижені тарылтады.
2. **Ел туралы мәлімет.** Елді ашып, валютасын, тілдерін және виза анықтамасын қараңыз. Қосымшадағы виза дерегі жергілікті көшірмеден оқылады. Сапар алдында [ҚР СІМ дерегін](https://www.gov.kz/org/mfa/activities/34741?lang=kk&parentId=3064) тексеру қажет.
3. **Сапарды сақтау.** Бетбелгіні басып, сапар күндерін, бюджетті және жазбаны енгізіңіз. Шығын қосқанда қалған қаражат қайта есептеледі.
4. **Чек-лист.** Дайын алты тармақты қосыңыз. Өз тармағыңызды қосып, атауын өзгертіп, қажет болмаса өшіріңіз. «Тек қалғандары» сүзгісі орындалған тапсырмаларды жасырады.
5. **Талдау.** Алты тапсырманың біреуін белгілесеңіз, орындалу деңгейі 17% болады. Талдау экраны жалпы дайындықты, алдағы сапарларды және шығындарды көрсетеді.
6. **Офлайн тексеру.** Интернетті өшіріп, қолданбаны қайта ашыңыз. Сақталған елдер мен тапсырмалар Room базасынан оқылады. Жаңа ауа райы мен валюта бағамдарын алу үшін желі қажет.

### Full нұсқасындағы броньдау

- [FlightSearch.kt](QAYDA-3.0-Full/app/src/main/java/kz/sapar/FlightSearch.kt) арқылы Астана мен Анкара арасындағы демо рейстердің уақытын және бағасын салыстыруға болады.
- [DemoHotels.kt](QAYDA-3.0-Full/app/src/main/java/kz/sapar/DemoHotels.kt) түн санын ескеріп, қонақүйдің жалпы құнын есептейді. Мысалы, 18 500 ₸ × 3 түн = 55 500 ₸.
- [Booking.kt](QAYDA-3.0-Full/app/src/main/java/kz/sapar/Booking.kt) бронь аяқталатын уақытты сақтайды. Экран жабылса да 15 минуттық мерзім жалғасады. Мерзімі өткен немесе төленген броньды қайта төлеуге болмайды.
- Бронь тарихы «Сапарлар» бөлімінде көрінеді. Жазбалар `demo_bookings` атты SharedPreferences қоймасында сақталады. **Нақты билет берілмейді және ақша алынбайды.**

## Топ мүшелері және жеке үлес

Файлдар мен коммиттер бастапқы топтық нұсқаға сілтейді. Full нұсқасында кейбір кластар бір файлға біріктірілген.

| Қатысушы | Жауапты бөлігі | Негізгі файлдары | Бастапқы коммиттері |
|---|---|---|---|
| Дөненбаева Айсұлу | Желі, API жауабын тексеру, DTO түрлендіру | [CountryDto.kt](app/src/main/java/kz/sapar/CountryDto.kt), [RestCountriesApi.kt](app/src/main/java/kz/sapar/RestCountriesApi.kt), [интернет рұқсаты](app/src/main/AndroidManifest.xml) | [2255c8b](https://github.com/arsendaurbaev21-shifr/QAYDA-Team/commit/2255c8b6f737d9bae551b9efbd88e9dbf94bbe2e) |
| Бекет Фатима | Room кестелері, DAO, кэш және желі қателері | [CountryEntity.kt](app/src/main/java/kz/sapar/CountryEntity.kt), [TravelDao.kt](app/src/main/java/kz/sapar/TravelDao.kt), [TravelDatabase.kt](app/src/main/java/kz/sapar/TravelDatabase.kt), [CountryRepository.kt](app/src/main/java/kz/sapar/CountryRepository.kt) | [0a12e9c](https://github.com/arsendaurbaev21-shifr/QAYDA-Team/commit/0a12e9c9b9bbdae43f4039c26de7b183a5b26c1a) |
| Жақсылықов Елдос | StateFlow, іздеу, аймақ сүзгісі және ел диалогы | [TravelViewModel.kt](app/src/main/java/kz/sapar/TravelViewModel.kt), [CountriesScreen.kt](app/src/main/java/kz/sapar/CountriesScreen.kt), [Theme.kt](app/src/main/java/kz/sapar/Theme.kt) | [d478823](https://github.com/arsendaurbaev21-shifr/QAYDA-Team/commit/d478823b4592e3b07c9b4d13caeb9f69d222d0d5) |
| Даурбаев Арсен | Навигация, сақталған сапарлар, чек-лист, тесттер, есеп және біріктіру | [MainActivity.kt](app/src/main/java/kz/sapar/MainActivity.kt), [SavedCountriesScreen.kt](app/src/main/java/kz/sapar/SavedCountriesScreen.kt), [ChecklistScreen.kt](app/src/main/java/kz/sapar/ChecklistScreen.kt), [CountryRepositoryTest.kt](app/src/test/java/kz/sapar/CountryRepositoryTest.kt) | [c83c05a](https://github.com/arsendaurbaev21-shifr/QAYDA-Team/commit/c83c05a1ac80802c14bf3f6940c2edcf60d56c0c) · [c783d0b](https://github.com/arsendaurbaev21-shifr/QAYDA-Team/commit/c783d0b980bb73e3d6eeedee3b8127a155b3dfa8) · [8b44ad8](https://github.com/arsendaurbaev21-shifr/QAYDA-Team/commit/8b44ad81faecd005c3fe5fcfa2db9916e71846ac) |

Төрт тармақтың біріктірілген күйі — [4dd73cf](https://github.com/arsendaurbaev21-shifr/QAYDA-Team/commit/4dd73cfc7f2518c101c9c8e33d2b96103e1f12d9). Full нұсқасы — [62c54c9](https://github.com/arsendaurbaev21-shifr/QAYDA-Team/commit/62c54c9e01ddf22e34466d1b1ea170b77707a788). Бастапқы авторлар мен коммит идентификаторлары сақталған.

## Архитектура және деректер ағыны

**Team.** Jetpack Compose интерфейсі ViewModel күйін бақылайды. `combine()` каталогты, сақталған кодтарды, іздеуді, аймақты және таңдалған елді біріктіреді. `stateIn` мен `WhileSubscribed(5_000)` экраннан соңғы бақылаушы ажырағаннан кейін ағынды бес секундқа дейін белсенді ұстайды. Елдің туы екі әріпті кодтан эмодзи түрінде құралады.

**Желі.** Team нұсқасында Retrofit сұрауы `fields` арқылы қажетті өрістерді таңдайды. OkHttp таймауты 15 секунд. `toEntity()` жарамсыз код пен бос атауды сүзеді. Full нұсқасында [Network.kt](QAYDA-3.0-Full/app/src/main/java/kz/sapar/Network.kt) REST Countries каталогының JSON көшірмесін пайдаланады, толық сұрауға 18 секунд береді. [TravelModel.kt](QAYDA-3.0-Full/app/src/main/java/kz/sapar/TravelModel.kt) дерекқор мен экран күйін байланыстырады.

**Офлайн жұмыс.** Алғашқы іске қосуда бос базаға APK ішіндегі `countries.json` жазылады. Жаңарту сәтті болса, Room елдерді код бойынша жаңартады. Таймаут, желі қатесі немесе бос жауап кезінде сақталған каталог қалады. Full нұсқасының DAO және Entity кластары [Database.kt](QAYDA-3.0-Full/app/src/main/java/kz/sapar/Database.kt) ішінде.

| Room кестесі | Мазмұны |
|---|---|
| Country | Ел коды, атауы, іздеу баламалары, астанасы, валютасы, тілдері, аймағы |
| Trip | Сақталған елдің коды |
| Task | Ел коды, тапсырма мәтіні және орындалу белгісі |
| Plan | Сапар мерзімі, бюджет және жазба |
| Expense | Ел коды, шығын санаты және сомасы |

Database Inspector ішіндегі тексеру сұрауы әр сақталған сапар үшін тапсырмалар мен орындалған тармақтар санын көрсетеді.

```sql
SELECT t.code, COUNT(a.id) AS total, COALESCE(SUM(a.done), 0) AS completed
FROM Trip AS t
LEFT JOIN Task AS a ON a.code = t.code
GROUP BY t.code
ORDER BY t.code
```

## Жинау және іске қосу

Android Studio, Android SDK 37 және Android 8.0 немесе жоғары құрылғы (API 26+) қажет. Жоба Gradle Wrapper-мен келеді. Алғашқы синхрондауда тәуелділіктерді жүктеу үшін интернет керек.

```powershell
git clone https://github.com/arsendaurbaev21-shifr/QAYDA-Team.git
Set-Location QAYDA-Team
# Топтық нұсқа
.\gradlew.bat assembleDebug testDebugUnitTest
# Full нұсқасы
Set-Location QAYDA-3.0-Full
.\gradlew.bat assembleDebug testDebugUnitTest
```

Android Studio ішінде таңдалған жобаны ашып, Gradle Sync аяқталған соң `app` конфигурациясы мен құрылғыны таңдап, **Run ▶** басыңыз. Әр жобаның өз папкасында APK файлы `app/build/outputs/apk/debug/app-debug.apk` жолына шығады. HTML тест есебі `app/build/reports/tests/testDebugUnitTest/index.html` ішінде.

<a id="tests"></a>
## Тестілеу нәтижелері

| Жинақ | Өткен тесттер | Тест кластары |
|---|---:|---|
| [Team](app/src/test/java/kz/sapar/) | 30/30 | NetworkTest (7), CountryRepositoryTest (6), PlannerTest (4), StatisticsTest (5), TravelToolsTest (8) |
| [Full](QAYDA-3.0-Full/app/src/test/java/kz/sapar/) | 31/31 | ApiGuardTest (1), BookingTest (4), PlannerTest (4), SaparTest (9), StatisticsTest (5), TravelToolsTest (8) |

Екі жинақта ортақ тесттер бар. Team нұсқасындағы FakeTravelDao нақты база ашпай, тапсырмаларды ел коды бойынша сүзуді, қалыпқа келтіруді, тапсырмалар ретін және прогресті тексереді.

**Эмулятордағы бақылау.** Android 15 құрылғысында Қазақстанды сақтап, алты тапсырманың біреуін белгіледік. Талдау 17% көрсетті. Қайта ашқанда деректер сақталды. SQLite тұтастық тексерісі `ok` нәтижесін берді.

**Жадты тексеру.** Pixel 7a эмуляторындағы `kz.sapar` процесінде LeakCanary бақылауы «0 Distinct Leaks» көрсетті. Орнатылған APK бақылау сомасы екі жинақтан да өзгеше болды. Бұл нәтиже бір бақылау сәтіне ғана қатысты. Android Studio Profiler скриншоты алынған жоқ.

## Жасанды интеллектіні қолдану декларациясы

ПМУА 007-26 бойынша қолданылған құралдар мен міндеттер төменде көрсетілген.

- **ChatGPT** арқылы архитектураны талқыладық, рөлдерді бөлдік және қорғау сұрақтарына жауап дайындадық.
- **Codex** Kotlin және Compose кодының бөліктерін, түсіндірмелер мен тесттерді дайындауға, Git қайшылықтарын шешуге, жобаларды жинауға, эмуляторды тексеруге және құжаттаманы рәсімдеуге көмектесті.
- **OpenAI Sound** таныстырылым видеосына аспаптық музыка мен қазақша синтетикалық дауыс дайындауға қолданылды.

## Дереккөздер

[REST Countries](https://github.com/restcountries/restcountries) · [Natural Earth](https://www.naturalearthdata.com/) · [Unicode CLDR](https://cldr.unicode.org/) · [Open-Meteo](https://open-meteo.com/) · [ExchangeRate-API](https://www.exchangerate-api.com/) · [ҚР СІМ](https://www.gov.kz/org/mfa/activities/34741?lang=kk&parentId=3064)

[Деректер лицензиясы](LICENSE-data.txt) · [Unicode лицензиясы](LICENSE-unicode.txt). Фотосуреттер — Unsplash (Киото photo-1493976040374-85c8e12f0c0e, Ыстанбұл photo-1524231757912-21f4fe3a7200, Париж photo-1502602898657-3e91760cbb34).
