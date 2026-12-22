# Verhaltensbeobachtung (Android)

Lokale, datenschutzfreundliche App zur Dokumentation von Verhaltensauffaelligkeiten
(z. B. im Kontext Schule/Kita/Familie). Adaption des Anfallstagebuch-Generators.

## Funktionen

- Knopf "Beobachtung starten" beginnt die Zeitmessung, ein Vordergrund-Dienst
  haelt den Timer; nach 30 Minuten erscheint ein neutraler Hinweis zum Stoppen
- Nach dem Stoppen oeffnet sich das Formular: Dauer automatisch uebernommen,
  Intensitaet (Farbskala), Stimmung (Emojis), Verhaltensweise,
  Massnahme/Reaktion, Situation/Ausloeser, Kontext/Taetigkeit, Ort, Notizen
- Modernes Material-3-Design: Dashboard mit Zaehler "Tage seit letztem Eintrag",
  aufklappbare Seitenleiste, untere Navigationsleiste (Start, Eintraege,
  Statistik) und Dark Mode nach System-Einstellung
- Eintragsliste mit Intensitaets-Farbmarkierung; Tippen oeffnet den Eintrag
  zum Bearbeiten (alle Felder werden vorausgefuellt), Langklick loescht
- Statistik-Seite: "Letzter Eintrag vor X Tagen", Balkendiagramme der letzten
  12 Monate und pro Wochentag, Ø pro Monat, laengster Abstand ohne Eintrag,
  haeufigste Situation/Ausloeser
- Kriterien-Seite: alle Wertelisten (Verhaltensweisen, Massnahmen, Ausloeser,
  Kontexte, Orte) selbst erweiterbar; dazu beliebig viele eigene Felder mit
  Antwortart Einfachauswahl, Mehrfachauswahl, Text oder Zahl. Das Formular
  baut sich daraus automatisch auf.
- Zwei-Wege-Sync ueber den Kalender: Beim Start der App werden eigene
  Kalender-Termine eingelesen (neue Eintraege werden uebernommen, geaenderte
  aktualisiert, im Kalender geloeschte auch lokal entfernt). Loeschen in der
  App entfernt den zugehoerigen Termin, Bearbeiten aktualisiert ihn. Die
  Termindaten stehen zusaetzlich maschinenlesbar (Base64, Marker
  "[verhaltensbeobachtung]") in der Terminbeschreibung.
- Optionaler Kalendereintrag pro Beobachtung (Haekchen im Formular): Das
  Ereignis landet im Android-Systemkalender und syncet damit automatisch auf
  alle Geraete mit demselben Kalender-Account. Der Zielkalender ist auf der
  Startseite waehlbar. Fuer Mehrgeraete-Betrieb auf jedem Geraet denselben
  Online-Kalender auswaehlen. Hinweis: Die App schreibt nur in den Kalender,
  der Account bestimmt, wo die Daten liegen. Fuer sensible Daten empfiehlt
  sich ein eigener Kalender oder ein selbst gehosteter Anbieter wie Nextcloud.
- CSV-Export (z. B. fuer Gespraeche mit Schule/Therapie), alles nur lokal
  gespeichert (Room-Datenbank)

## APK direkt auf GitHub bauen (ohne lokale Installation)

1. Neues Repository auf GitHub erstellen (z. B. "verhaltensbeobachtung").
2. Diesen Projektordner hochladen bzw. pushen (Branch "main").
   GitHub erkennt automatisch den Workflow unter .github/workflows/.
3. Den Durchlauf "APK bauen" im Tab "Actions" starten bzw. abwarten.
4. Den fertigen Durchlauf oeffnen und unter "Artifacts"
   "Verhaltensbeobachtung-debug-apk" herunterladen und entpacken.
5. Die APK auf dem Handy installieren ("Aus unbekannten Quellen" erlauben).

Alternativ geht auch alles im Browser: Repository mit GitHub Codespaces
oeffnen, dort "bash create-verhaltensbeobachtung.sh" ausfuehren, den erzeugten
Ordner committen, dann baut Actions die APK automatisch.

## Lokal in Android Studio bauen

1. Diesen Ordner in Android Studio oeffnen (File > Open).
2. Wenn Studio nach dem Gradle Wrapper fragt, diesen erstellen lassen
   (Gradle 8.2, siehe gradle/wrapper/gradle-wrapper.properties).
3. Projekt synchronisieren, dann Run oder
   Build > Build Bundle(s)/APK(s) > Build APK(s).

Die Debug-APK liegt danach unter app/build/outputs/apk/debug/.

## Hinweise zur Adaption

- Fachliche Felder: "Schweregrad" wurde zu "Intensitaet", "Anfallstyp" zu
  "Verhaltensweise", "Notfallmedikament" zu "Massnahme/Reaktion",
  "Ausloeser" zu "Situation/Ausloeser", "Aktivitaet" zu "Kontext/Taetigkeit".
- Die 3-Minuten-Notfallwarnung des Anfallstagebuchs wurde durch einen
  neutralen Hinweis nach 30 Minuten ersetzt (Schwelle in BehaviorTimerService
  und TimerActivity: secs >= 1800).
- Moegliche Erweiterung: ein eigenes Feld "Beobachtet von" (Person) fuer
  die Dokumentation durch mehrere Bezugspersonen.

## Ausbaustufen

1. Sperrbildschirm-Button: TimerActivity mit setShowWhenLocked(true) und
   turnScreenOn, damit die Messung auch bei gesperrtem Bildschirm startet.
2. PDF-Bericht anstelle von reinem CSV.
3. Export/Filter nach Zeitraum fuer Berichte an Schule oder Therapie.
