# QAYDA 3.0 Full

Бұл папка дербес Android Studio жобасы. **File → Open** арқылы осы папканы ашыңыз. Gradle Sync аяқталған соң **app → Run** таңдаңыз.

[Толық есеп және команда](../README.md) · [Kotlin коды](app/src/main/java/kz/sapar/) · [JUnit тесттері](app/src/test/java/kz/sapar/)

## Жаңа мүмкіндіктер

Рейстерді уақыт пен баға бойынша салыстыру, қонақүйдің жалпы құнын есептеу, 15 минутқа броньдау, демо төлем мен тапсырыстар тарихы. Нақты төлем жасалмайды.

## Windows жүйесінде жинау

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

APK жинақталғаннан кейін `app/build/outputs/apk/debug/app-debug.apk` жолында болады. Team нұсқасымен бірдей `kz.sapar` идентификаторы қолданылады.
