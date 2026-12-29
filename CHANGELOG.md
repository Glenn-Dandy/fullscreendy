# Changelog

Alle nennenswerten Änderungen. Versionsschema: `MAJOR.MINOR.PATCH`,
Vorabversionen als `-dev.N`.

## 0.4.13 – 2026-12-29

### Neu
- Einstellungen lassen sich über `SettingsActivity` direkt öffnen, z. B. aus einem
  Activity-Launcher oder per `adb`. Eine gesetzte PIN wird abgefragt. (#2, danke @smihael)
- Der Wisch vom linken Rand öffnet das Menü auch bei Gestensteuerung. „Zurück" geht im
  Dashboard eine Seite zurück und öffnet auf der Startseite das Menü, statt die App zu
  verlassen.
- Fehlt der Bewegungserkennung die Kamera-Berechtigung, steht das jetzt in den Einstellungen.
- Dev-Versionen finden neuere Dev-Versionen.

### Behoben
- MQTT verbindet sich auch dann, wenn der Broker beim Start noch nicht erreichbar ist.
- Ist der Dashboard-Server nicht erreichbar, versucht es die App alle 15 s erneut.
- Beendet Android den WebView-Prozess, wird die Anzeige neu aufgebaut, statt dass die App abstürzt.
- Ungültige MQTT-Eingaben, z. B. ein Leerzeichen im Host, bringen den Dienst nicht zum Absturz.
- `screen` meldet auch automatisches Abdunkeln, Aufwecken per Berührung und die Power-Taste,
  `url` nach dem Aufwecken wieder das Standard-Dashboard.
- Nach dem Aufwecken erscheint die Startseite, auch wenn im Dashboard ein Link geöffnet war.
- Eine fehlgeschlagene Update-Prüfung meldet nicht mehr „neueste Version".
- Die Benachrichtigung zeigt den echten MQTT-Status.

### Sicherheit
- Login, Zertifikatsausnahme und Mikrofon gelten nur noch für den Host des Dashboards, nicht
  für andere Seiten oder eingebettete Inhalte fremder Hosts.
- Einstellungen samt Passwörtern landen nicht mehr im Android-Backup.

### Geändert
- Text-to-Speech spricht in der Systemsprache statt immer Deutsch.
- Über-Seite neu geordnet. „Fehler melden" und „Funktion vorschlagen" öffnen ein GitHub-Issue
  mit App-Version, Android-Version und Gerätemodell.
- Lizenzzeile und wozise-Logo am Seitenende, beide verlinken auf wozise.de.
- README und Store-Texte gekürzt und veraltete Angaben korrigiert.
- Bibliotheken und Build-Werkzeuge aktualisiert, u. a. Compose, CameraX 1.7, DataStore 1.3,
  Kotlin 2.5, Android Gradle Plugin 9.5 und Gradle 9.9. Zum Bauen ist SDK 37.2 nötig,
  `targetSdk` bleibt 35.

## 0.4.12 – 2026-10-19

### Geändert
- **Das WebView fragt nicht mehr bei Google nach.** Android schaltet im WebView
  standardmäßig Safe Browsing ein, das bei jedem Seitenaufruf die Adresse an Google
  meldet. Beides ist jetzt abgeschaltet, über `android.webkit.WebView.EnableSafeBrowsing`
  im Manifest und zusätzlich über `safeBrowsingEnabled = false` am WebView selbst. Dazu
  `android.webkit.WebView.MetricsOptOut`, womit die WebView-Nutzungsstatistik entfällt.
  Damit spricht die App im Auslieferungszustand wirklich nur mit Dashboard und Broker.
- Store-Beschreibung: Die Zeile „All files access“ war seit der SAF-Umstellung in 0.4.10
  falsch und beschreibt nun die Ordnerauswahl.
  (beides aus der F-Droid-Review, danke @linsui, @mezinster, @sookoothaii1 und @gitubpatrice)

## 0.4.11 – 2026-10-05

### Geändert
- **Die Update-Prüfung ist standardmäßig aus.** Die Über-Seite fragt `api.github.com` nur
  noch auf Knopfdruck; wer es automatisch möchte, schaltet es unter *System* ein. Damit
  spricht die App im Auslieferungszustand ausschließlich mit Dashboard und Broker.
- **Beim Start wird nur noch die Benachrichtigungs-Berechtigung abgefragt.** Kamera und
  Mikrofon gehören zu optionalen Funktionen und werden dort erfragt, wo man sie
  einschaltet, also in den Einstellungen.
- `requestLegacyExternalStorage` aus dem Manifest entfernt, seit der SAF-Umstellung in
  0.4.10 ohne Funktion.
- README: Der Update-Abschnitt beschrieb noch den in 0.4.9 entfernten In-App-Download.

(alles aus der F-Droid-Review, danke @linsui, @mezinster und @gitubpatrice)

## 0.4.10 – 2026-09-24

### Geändert
- **Keine Speicher-Berechtigung mehr.** Der Sound-Ordner wird unter *Einstellungen → Töne*
  über die Android-Ordnerauswahl (Storage Access Framework) freigegeben; die App erhält
  genau diesen Ordner. `MANAGE_EXTERNAL_STORAGE` und `READ_EXTERNAL_STORAGE` sind
  entfallen. Ohne Auswahl wird der app-eigene Ordner genutzt.
  (Auf Wunsch der F-Droid-Review, danke @linsui und @gitubpatrice)
- Hinweis am URL-Feld: Die aktuelle Dashboard-URL wird als MQTT-Reading veröffentlicht –
  Zugangsdaten gehören in die Login-Felder, nicht in die URL.

## 0.4.9 – 2026-08-20

### Geändert
- **Kein In-App-Download mehr.** Die Über-Seite prüft weiterhin auf neue Versionen und
  verlinkt die Release-Seite; heruntergeladen und installiert wird im Browser bzw. über
  F-Droid. Damit entfällt die Berechtigung *Unbekannte Apps installieren*
  (`REQUEST_INSTALL_PACKAGES`) vollständig, und es gibt wieder **einen** Build für alle
  Bezugsquellen statt zweier Varianten.

## 0.4.8 – 2026-08-20

### Für F-Droid
- Der von AGP eingebettete, Google-signierte Abhängigkeits-Metadatenblock wird nicht mehr
  ins APK geschrieben (`dependenciesInfo`). Er unterscheidet sich bei jedem Build und
  verhinderte damit reproduzierbare Builds. An der App selbst ändert sich nichts.

## 0.4.7 – 2026-08-20

### Geändert
- **PIN-Schutz ist standardmäßig aus.** Auf einem Wandtablet zuhause ist die Abfrage bei
  jedem Handgriff lästiger als nützlich; wer sie braucht, schaltet sie unter *System* ein.
  Wirkt nur bei Neuinstallationen.

### Für F-Droid
- Neue Flavor-Dimension `distribution`: **github** mit In-App-Update, **fdroid** ohne
  Updater und ohne `REQUEST_INSTALL_PACKAGES` – F-Droid aktualisiert selbst.
- Ohne `keystore.properties` wird keine Signier-Konfiguration mehr angelegt, der Build
  liefert dann ein unsigniertes APK statt zu scheitern.
- Gradle-Wrapper im Repo, Distribution über Prüfsumme festgenagelt; `vcsInfo` bleibt aus
  dem Release-APK (reproduzierbare Builds).

## 0.4.6 – 2026-08-20

### Neu
- **Mehrere Dashboards (bis zu 3)** mit eigenem Namen, URL, Login und
  Zertifikats-Einstellung je Dashboard. Ein Dashboard ist das **Standard-Dashboard**
  und wird nach jedem Aufwecken wieder angezeigt; das Seitenmenü listet alle zum
  Umschalten auf. Neu dazu der MQTT-Befehl `cmd/dashboard` sowie die Readings
  `dashboard` und `dashboardName`.
- **Sprachsteuerung im Dashboard:** `getUserMedia`-Anfragen der geladenen Seite können
  freigegeben werden (Auswahl unter *Verhalten → Mikrofon*), und die JS-Brücke
  `window.fullscreendy.textToSpeech()` ersetzt das in der Android-WebView fehlende
  `speechSynthesis`.
- **PIN-Schutz abschaltbar.**

### Geändert
- Einstellungen neu sortiert (*Dashboards* zuerst, *Verbindung* nur noch MQTT/Topics),
  Menüs und Über-Seite überarbeitet; Update-Download zeigt den Fortschritt in Prozent.
- Mikrofon-Nutzung ist eine Auswahl statt zweier Schalter – *Wecken bei Ton* und
  *Sprachsteuerung* schließen sich physikalisch aus.

### Behoben
- **Pull-to-Refresh löste beim Hochscrollen aus.** Jetzt lädt nur ein Zug nach unten
  neu, der am Seitenanfang beginnt. ([#1](https://github.com/Glenn-Dandy/fullscreendy/issues/1))

## 0.4.5 – 2026-07-21
- Android 9 (API 28), Dashboard-Login (HTTP Basic Auth), selbst-signierte Zertifikate
  zulassen, In-App-Update, Auto-Speichern der Einstellungen sowie zahlreiche
  Verbesserungen für den Dauerbetrieb (LOW_MEMORY, Auto-Wiederherstellung der UI).
