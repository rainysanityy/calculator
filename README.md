# Rechner

Taschenrechner für Android im Material-3-Expressive-Design, ausgelegt auf Datenschutz
und Sicherheit (GrapheneOS). Kotlin, Jetpack Compose, keine Drittanbieter-Bibliotheken.

## Funktionen

- Grundrechenarten, Klammern, Prozent, Potenz, Quadrat, Quadratwurzel, Fakultät
- Über die Taste „fx": sin, cos, tan (Grad oder Bogenmaß), ln, log, π und e
- Exakte Dezimalrechnung (`0,1 + 0,2 = 0,3`), 12 signifikante Stellen in der Anzeige
- Live-Vorschau des Ergebnisses, Verlauf der letzten 20 Rechnungen (antippen = übernehmen)
- Langes Drücken auf die Anzeige kopiert den Wert (als „sensibel" markiert)
- Einstellungen: Design (System/Hell/Dunkel), dynamische Farben, Tausendertrennzeichen,
  Winkelmaß, Tastenvibration, Bildschirmschutz, Verlauf, „Beim Verlassen löschen"
- Dynamische Systemfarben, hell/dunkel, federnde Tasten mit Form-Morphing
- Deutsch und Englisch

## Datenschutz und Sicherheit

| Maßnahme | Umsetzung |
|---|---|
| Keine Berechtigungen | Manifest fordert nichts an; `INTERNET` und `ACCESS_NETWORK_STATE` werden beim Manifest-Merge aktiv entfernt. Der CI-Build bricht ab, sobald die fertige APK doch eine `android.permission.*` enthält. |
| Minimale Datenspeicherung | Gespeichert werden ausschließlich die Einstellungen (App-private SharedPreferences, vom Backup ausgeschlossen). Ausdruck und Verlauf liegen nur im Arbeitsspeicher; mit „Beim Verlassen löschen" werden sie verworfen, sobald die App in den Hintergrund geht. |
| Kein Backup | `allowBackup="false"`, Cloud-Backup und Geräte-Transfer per `data_extraction_rules.xml` ausgeschlossen. |
| Bildschirmschutz | `FLAG_SECURE` ab dem ersten Frame (keine Screenshots, keine Aufnahme, leere Vorschau in der App-Übersicht). In den Einstellungen abschaltbar; Standard ist „an". |
| Tapjacking-Schutz | Eingaben werden verworfen, solange ein fremdes Fenster die App überdeckt. |
| Keine Tastatur-App | Eingabe nur über eigene Tasten, es wird nie eine IME geöffnet. |
| Zwischenablage | Kopierte Werte tragen `EXTRA_IS_SENSITIVE`. |
| Minimale Angriffsfläche | Einzige exportierte Komponente ist die Launcher-Activity, ohne weitere Intent-Filter. |
| Sicherer Rechenkern | Eigener Parser (kein `eval`, keine Script-Engine), feste Grenzen für Länge, Schachtelung und Zahlengröße, Fuzz-Test im Projekt. |
| Speichersicherheit | Kein nativer Code; `memtagMode="sync"` für Hardware Memory Tagging. |
| Kein Tracking | Keine Analytics, keine Play-Services, kein Logging (Log-Aufrufe werden im Release zusätzlich entfernt). |
| Build | Nur `google()` und `mavenCentral()`, kein Dependency-Metadaten-Block in der APK, R8 aktiv, nur APK-Signatur v2/v3. GitHub-Actions auf Commit-SHAs gepinnt, Android Lint im Build, Dependabot für Updates. |

Hinweis: In der zusammengeführten Manifest-Datei taucht
`<Paket>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` auf. Das ist eine app-interne
Signatur-Berechtigung aus `androidx.core`, keine Systemberechtigung.

## Bauen

Über GitHub: Repository pushen, der Workflow „Build APK" läuft automatisch und legt die APK
als Artefakt `rechner-apk` ab.

Lokal: `./gradlew testDebugUnitTest assembleDebug` (JDK 17 oder neuer, Android SDK 37).

### Signierte Release-APK

Ohne Schlüssel baut der Workflow eine Debug-APK. Für eine Release-APK mit festem Schlüssel
(nötig, damit Updates installierbar bleiben) einmalig einen Keystore erzeugen:

```
keytool -genkeypair -v -keystore release.jks -alias rechner -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 release.jks
```

und diese Repository-Secrets anlegen: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`,
`KEY_PASSWORD`. Den Keystore selbst nie einchecken.

## Versionen

Die Versionen stehen zentral in `gradle/libs.versions.toml` (Stand Dezember 2026:
AGP 9.5.3, Gradle 9.6.0, Compose 1.13.1, Material 3 1.5.0, compileSdk 37.1). AGP 9 bringt Kotlin selbst mit;
die Version von `kotlin` in der Datei muss zur Kotlin-Version von AGP passen. Meldet der
erste Build einen Versionskonflikt, ist das die Stelle zum Anpassen.

Noch offen: Gradle-Dependency-Verification (`./gradlew --write-verification-metadata sha256`)
und eine Prüfsumme für die Gradle-Distribution (`distributionSha256Sum`).
