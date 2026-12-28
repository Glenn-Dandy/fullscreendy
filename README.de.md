# FullScreendy

![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)

[English](README.md) · **Deutsch**

Vollbild-Kiosk-Browser für Android-Wandtablets. Zeigt ein FHEM-Dashboard an und bindet das
Tablet per MQTT als Gerät in FHEM ein. Läuft ab Android 9 und auf Fire OS 7.

- Bis zu 3 Dashboards, jeweils mit eigener URL, eigenem Login und Zertifikats-Einstellung
- Meldet Akku, Ladezustand, Temperatur, Bewegung, Bildschirm, Helligkeit und Lautstärke
- Nimmt MQTT-Befehle an: Text sprechen, Töne abspielen, Bildschirm an/aus, Helligkeit,
  Lautstärke, Dashboard oder URL wechseln, neu laden, sperren
- Weckt den Bildschirm bei Bewegung (Kamera) oder Ton
- Oberfläche auf Deutsch und Englisch

Signierte APKs: [Releases](https://github.com/Glenn-Dandy/fullscreendy/releases)

## Einrichtung

1. App starten. Ohne eingetragene URL öffnen sich die Einstellungen.
2. *Dashboards*: URL eintragen, z. B. `http://192.168.1.10:8083/fhem/floorplan/Wohnung`.
   Name und Login (HTTP Basic Auth) sind optional. Selbst-signierte Zertifikate nur im
   eigenen LAN erlauben. Login und Zertifikatsausnahme gelten nur für den Host dieser URL.
   Das Standard-Dashboard (Stern) erscheint beim Start und nach jedem
   Aufwecken.
3. *Verbindung*: MQTT-Host und Port, bei Bedarf Benutzer, Passwort und TLS. Das Basis-Topic
   ist standardmäßig `fhem/tablet`, die Geräte-ID `tablet1`.
4. Zurück zum Dashboard. Gespeichert wird etwa 1 s nach der letzten Änderung automatisch.

**Menü:** vom linken Rand einwischen. Es enthält MQTT-Status, Dashboards, Neu laden, Cache
leeren, Bildschirm aus, Einstellungen, Über und App beenden. „Zurück" geht im Dashboard eine
Seite zurück und öffnet auf der Startseite ebenfalls das Menü.

**Einstellungen ohne Wischen öffnen:** `SettingsActivity` aus einem Activity-Launcher
starten oder `adb shell am start -n de.kewl.fullscreendy/.SettingsActivity` ausführen.

**PIN:** standardmäßig aus, einschaltbar unter *System*. Die voreingestellte PIN ist `0000`.
Sie wird auch beim direkten Start von `SettingsActivity` abgefragt.

**Autostart:** *System → Beim Booten starten*. Bei manchen Herstellern (z. B. Xiaomi,
Huawei) muss der Autostart zusätzlich in den Android-Einstellungen erlaubt werden. Die App
ersetzt den Launcher nicht; zum Verriegeln des Tablets Androids Screen Pinning nutzen.

### Berechtigungen

Nach Bedarf unter *System → Berechtigungen* erteilen:

| Berechtigung | Wofür |
|---|---|
| Kamera | Bewegungserkennung; es wird kein Bild gespeichert oder übertragen |
| Mikrofon | Wecken bei Ton (nur Lautstärke) oder Sprachsteuerung im Dashboard |
| Geräteadmin | `cmd/lock` und Bildschirm ausschalten |
| Helligkeitssteuerung | voller Helligkeitsbereich |
| Akku-Optimierung deaktivieren | Android beendet die App nicht im Hintergrund |
| Über anderen Apps anzeigen | holt das Dashboard zurück, wenn Android die App beendet hat |

## MQTT-Topics

Basis: `<Basis-Topic>/<Geräte-ID>`, z. B. `fhem/tablet/tablet1`.

**Meldungen des Tablets (retained):**

| Topic | Werte |
|---|---|
| `…/status` | `online` / `offline` (Last-Will) |
| `…/battery` | `0`–`100` |
| `…/charging` | `on` / `off` |
| `…/plug` | `ac` / `usb` / `wireless` / `none` |
| `…/batteryTemp` | z. B. `24.5` |
| `…/motion` | `on` / `off` |
| `…/presence` | `present` / `absent` |
| `…/screen` | `on` / `off` (auch abgedunkelt) |
| `…/brightness` | `0`–`100` oder `auto` |
| `…/volume` | `0`–`100` (Medienlautstärke) |
| `…/url` | aktuell geladene URL |
| `…/dashboard` | Nummer des sichtbaren Dashboards (`1`–`3`) |
| `…/dashboardName` | dessen Anzeigename |
| `…/ip` | IPv4-Adresse |
| `…/appVersion` | App-Version, z. B. `0.2.0` |
| `…/androidVersion` | z. B. `13 (SDK 33)` |

**Befehle (`…/cmd/…`):**

| Topic | Payload | Wirkung |
|---|---|---|
| `cmd/tts` | beliebiger Text | spricht den Text (Aliase: `say`, `speak`) |
| `cmd/mediaplay` | `ordner/sound.mp3` | spielt gespeicherte Tondatei ab (Aliase: `media`, `play`) |
| `cmd/mediastop` | (egal) | stoppt die Wiedergabe |
| `cmd/url` | URL | lädt eine andere Seite und meldet sie als `url`-Reading |
| `cmd/dashboard` | `1`–`3` oder Name | schaltet auf dieses Dashboard um (Alias: `db`) |
| `cmd/reload` | (egal) | lädt die Seite neu |
| `cmd/clearcache` | (egal) | leert den Browser-Cache |
| `cmd/screen` | `on` / `off` | weckt das Display physisch (an) bzw. schwarzes Overlay (aus) |
| `cmd/screensaver` | `on` / `off` | wie `screen`, invertiert |
| `cmd/brightness` | `0`–`100` oder `auto` | Helligkeit (voller Bereich mit „Helligkeitssteuerung erlauben") |
| `cmd/volume` | `0`–`100` | Medienlautstärke (TTS/Töne) |
| `cmd/lock` | (egal) | sperrt den Bildschirm (benötigt Geräteadmin) |
| `cmd/unlock` | (egal) | weckt & löst den (unsicheren) Sperrbildschirm |
| `cmd/vibrate` | Dauer in ms (leer = 200) | Vibrations-Feedback, max. 5000 ms |

**Töne:** Ordner unter *Einstellungen → Töne* auswählen. Die App erhält nur auf diesen
Ordner Zugriff. Unterordner mit `/` trennen, `http…`-URLs werden gestreamt. Ohne Auswahl
nutzt die App `Android/data/de.kewl.fullscreendy/files/sounds`.

## FHEM-Konfiguration

Voraussetzung ist ein `MQTT2_SERVER` oder ein `MQTT2_CLIENT`, der mit dem Broker verbunden
ist. Per `autocreate` legt FHEM das `MQTT2_DEVICE` bei der ersten Nachricht an. Manuell:

```
define fullscreendy MQTT2_DEVICE
attr fullscreendy readingList fhem/tablet/tablet1/status:.* status \
  fhem/tablet/tablet1/battery:.* battery \
  fhem/tablet/tablet1/charging:.* charging \
  fhem/tablet/tablet1/plug:.* plug \
  fhem/tablet/tablet1/batteryTemp:.* batteryTemp \
  fhem/tablet/tablet1/motion:.* motion \
  fhem/tablet/tablet1/presence:.* presence \
  fhem/tablet/tablet1/screen:.* screen \
  fhem/tablet/tablet1/brightness:.* brightness \
  fhem/tablet/tablet1/volume:.* volume \
  fhem/tablet/tablet1/url:.* url \
  fhem/tablet/tablet1/ip:.* ip \
  fhem/tablet/tablet1/appVersion:.* appVersion \
  fhem/tablet/tablet1/androidVersion:.* androidVersion
```

Die Set-Befehle selbst ergänzen (`fullscreendy` durch den eigenen Gerätenamen ersetzen):

```
attr fullscreendy setList screenOn:noArg   fhem/tablet/tablet1/cmd/screen on \
  screenOff:noArg  fhem/tablet/tablet1/cmd/screen off \
  reload:noArg     fhem/tablet/tablet1/cmd/reload 1 \
  clearCache:noArg fhem/tablet/tablet1/cmd/clearcache 1 \
  lock:noArg       fhem/tablet/tablet1/cmd/lock 1 \
  unlock:noArg     fhem/tablet/tablet1/cmd/unlock 1 \
  mediaStop:noArg  fhem/tablet/tablet1/cmd/mediastop 1 \
  brightness:slider,0,1,100 fhem/tablet/tablet1/cmd/brightness $EVTPART1 \
  volume:slider,0,1,100 fhem/tablet/tablet1/cmd/volume $EVTPART1 \
  url:textField       fhem/tablet/tablet1/cmd/url $EVTPART1 \
  mediaPlay:textField fhem/tablet/tablet1/cmd/mediaplay $EVTPART1 \
  say:textField {my @a=split(" ",$EVENT);; shift(@a);; return "fhem/tablet/tablet1/cmd/tts ".join(" ",@a)}
attr fullscreendy stateFormat online battery %
```

`$EVTPART1` übernimmt nur das erste Wort. Bei `say` gibt der Perl-Ausdruck den ganzen Satz
weiter.

Beispiele:

```
# Bei Bewegung Licht an
define n_flur_licht notify tablet1:motion:.on set Flurlicht on

# Klingel-Sound abspielen (Datei im Sound-Ordner)
set MQTT2_Broker publish fhem/tablet/tablet1/cmd/mediaplay tuerklingel.mp3
```

## Verhalten und Anzeige

- **Zum Aktualisieren nach unten ziehen** wirkt nur, wenn der Zug am Seitenanfang beginnt.
- **Bewegungs-Empfindlichkeit:** verringern, wenn wechselndes Licht den Bildschirm weckt.
  Gleichmäßige Helligkeitsänderungen werden bereits herausgerechnet.
- **Test-Indikatoren:** Grüner Punkt und kurzes Vibrieren zeigen jede erkannte Bewegung
  oder jeden Ton an.
- **Bildschirm abdunkeln** (Standard 60 s, 0 = nie) legt eine schwarze Fläche über das
  Dashboard. Der Bildschirm bleibt an, damit Kamera und Mikrofon ihn wecken können.
- **Bildschirm ausschalten** (Standard 0 = nie) schaltet ihn wirklich aus. Danach wecken nur
  noch Berührung, Power-Taste oder `cmd/screen on`, Bewegung nicht mehr.
- **Periodischer Reload** (Standard 6 h, 0 = aus) gibt WebView-Speicher frei, der über Tage
  anwächst.

## JavaScript-Schnittstelle

Der Android-WebView fehlt `speechSynthesis`. Dashboards können stattdessen das hier nutzen:

```js
fullscreendy.textToSpeech("Der Keller ist zu kalt");  // spricht über Android-TTS
fullscreendy.stopSpeech();
fullscreendy.getVersion();                            // z. B. "0.4.6"
```

Text-to-Speech muss unter *Einstellungen → Verhalten* aktiv sein und spricht in der
Systemsprache.

**Mikrofon im Dashboard:** unter *Einstellungen → Verhalten → Mikrofon* die Option
*Sprachsteuerung im Dashboard* wählen. Das Dashboard muss über HTTPS laufen. Wecken bei Ton
ist dann nicht gleichzeitig möglich.

In [`tools/`](tools/README.md) liegen ein Patch für das FHEM-Skript
[VoiceControl](https://wiki.fhem.de/wiki/FHEMWEB/VoiceControl:_Web-STT_%26_Hardware-Wakeword)
und ein Diagnose-Panel für die Sprach-APIs des Browsers.

## Bekannte Grenzen

- `cmd/unlock` kann einen per PIN oder Muster gesicherten Sperrbildschirm nicht umgehen.
- Nach dem Booten starten Kamera und Mikrofon erst, wenn die App einmal im Vordergrund war.
- Autostart funktioniert nicht bei jedem Hersteller zuverlässig.
- Selbst-signierte Zertifikate werden beim MQTT-Broker nicht unterstützt.
- Androids grüner Kamera-Punkt bleibt sichtbar, solange die Bewegungserkennung läuft.

## Fehlersuche

Verschwindet die App nach Stunden im Betrieb: Akku-Optimierung deaktivieren, *Über anderen
Apps anzeigen* erlauben und den periodischen Reload eingeschaltet lassen.

- Das MQTT-Reading `lastExit` nennt den Grund für das letzte Prozessende, z. B. `CRASH`,
  `ANR` oder `LOW_MEMORY`.
- Log-Datei mit Speicherwerten und Absturzberichten (per `adb pull`):
  `Android/data/de.kewl.fullscreendy/files/logs/app.log`

## Updates

Die App installiert Updates nicht selbst. *Über* fragt bei `api.github.com` nach einer neuen
Version, wenn du auf *Nach Updates suchen* tippst. Die automatische Prüfung lässt sich unter
*System* einschalten und ist standardmäßig aus. Sonst verbindet sich die App nur mit
Dashboard und Broker.

## Bauen

Benötigt Android SDK 37.2 und JDK 17.

```bash
./gradlew assembleDebug                  # app/build/outputs/apk/debug/
./gradlew assembleRelease                # signiertes Release (braucht keystore.properties)
./gradlew assembleDev -PdevNum=1         # Vorabversion 0.x.y-dev.1
```

Ohne `keystore.properties` ist das Release-APK unsigniert. GitHub und F-Droid nutzen
denselben Build, siehe [`fdroid/README.md`](fdroid/README.md).

### Architektur

```
MainActivity ──── WebView (Vollbild-Dashboard) + Menü/Overlay/Helligkeit
      ▲  KioskBus (Befehle)
      │
KioskService (Foreground) ── MqttManager (Paho, Auto-Reconnect, Last-Will)
      ├── BatteryMonitor   → …/battery, …/charging, …
      ├── TtsManager       ← …/cmd/tts
      ├── MediaManager     ← …/cmd/mediaplay
      ├── SoundDetector    → weckt (AudioRecord, Lautstärke)
      └── MotionDetector   → …/motion, …/presence (CameraX, lichtkompensiert)
```

## Lizenz

[MIT](LICENSE) © Glenn-Dandy. Genutzte Bibliotheken behalten ihre eigenen Lizenzen.
