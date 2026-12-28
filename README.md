# FullScreendy

![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)

**English** · [Deutsch](README.de.md)

Fullscreen kiosk browser for Android wall tablets. Shows an FHEM dashboard and connects
the tablet to FHEM as a device over MQTT. Runs on Android 9+ and Fire OS 7.

- Up to 3 dashboards, each with its own URL, login and certificate setting
- Reports battery, charging state, temperature, motion, screen, brightness and volume
- Accepts MQTT commands: speak text, play sounds, screen on/off, brightness, volume,
  switch dashboard or URL, reload, lock
- Wakes the screen on camera motion or sound
- Interface in English and German

Signed APKs: [Releases](https://github.com/Glenn-Dandy/fullscreendy/releases)

## Setup

1. Start the app. Without a configured URL it opens the settings.
2. *Dashboards*: enter a URL, e.g. `http://192.168.1.10:8083/fhem/floorplan/Home`.
   Name and login (HTTP Basic Auth) are optional. Only allow self-signed certificates on
   your own LAN. Login and certificate exception only apply to the host of this URL.
   The default dashboard (star) is shown at start and after every wake-up.
3. *Connection*: MQTT host and port, optionally user, password and TLS. Default base topic
   is `fhem/tablet`, default device ID `tablet1`.
4. Go back to the dashboard. Settings save themselves about 1 s after the last change.

**Menu:** swipe in from the left edge. It holds MQTT status, dashboards, reload, clear
cache, screen off, settings, about and exit. Back goes back one page in the dashboard and
also opens the menu on the start page.

**Opening settings without the swipe:** start `SettingsActivity` from an activity launcher
or run `adb shell am start -n de.kewl.fullscreendy/.SettingsActivity`.

**PIN:** off by default, enable it under *System*. The default PIN is `0000`. It is also
requested when `SettingsActivity` is started directly.

**Autostart:** *System → Start on boot*. Some manufacturers (Xiaomi, Huawei and others)
also require allowing autostart in the Android settings. The app does not replace the
launcher; to lock the tablet down, use Android screen pinning.

### Permissions

Grant them under *System → Permissions*, as needed:

| Permission | Used for |
|---|---|
| Camera | motion detection; no image is stored or transmitted |
| Microphone | wake on sound (loudness only) or voice control in the dashboard |
| Device admin | `cmd/lock` and turning the screen off |
| Brightness control | full brightness range |
| Ignore battery optimization | keeps Android from stopping the app in the background |
| Display over other apps | brings the dashboard back after Android has killed the app |

## MQTT topics

Base: `<base-topic>/<device-id>`, e.g. `fhem/tablet/tablet1`.

**Reported by the tablet (retained):**

| Topic | Values |
|---|---|
| `…/status` | `online` / `offline` (last will) |
| `…/battery` | `0`–`100` |
| `…/charging` | `on` / `off` |
| `…/plug` | `ac` / `usb` / `wireless` / `none` |
| `…/batteryTemp` | e.g. `24.5` |
| `…/motion` | `on` / `off` |
| `…/presence` | `present` / `absent` |
| `…/screen` | `on` / `off` (also when dimmed) |
| `…/brightness` | `0`–`100` or `auto` |
| `…/volume` | `0`–`100` (media volume) |
| `…/url` | currently loaded URL |
| `…/dashboard` | number of the visible dashboard (`1`–`3`) |
| `…/dashboardName` | its display name |
| `…/ip` | IPv4 address |
| `…/appVersion` | app version, e.g. `0.2.0` |
| `…/androidVersion` | e.g. `13 (SDK 33)` |

**Commands (`…/cmd/…`):**

| Topic | Payload | Effect |
|---|---|---|
| `cmd/tts` | any text | speaks the text (aliases: `say`, `speak`) |
| `cmd/mediaplay` | `folder/sound.mp3` | plays a stored sound file (aliases: `media`, `play`) |
| `cmd/mediastop` | (any) | stops playback |
| `cmd/url` | URL | loads another page and reports it as the `url` reading |
| `cmd/dashboard` | `1`–`3` or name | switches to that dashboard (alias: `db`) |
| `cmd/reload` | (any) | reloads the page |
| `cmd/clearcache` | (any) | clears the browser cache |
| `cmd/screen` | `on` / `off` | physically wakes the display (on) or black overlay (off) |
| `cmd/screensaver` | `on` / `off` | like `screen`, inverted |
| `cmd/brightness` | `0`–`100` or `auto` | brightness (full range with “Allow brightness control”) |
| `cmd/volume` | `0`–`100` | media volume (TTS/sounds) |
| `cmd/lock` | (any) | locks the screen (needs device admin) |
| `cmd/unlock` | (any) | wakes & dismisses the (insecure) lock screen |
| `cmd/vibrate` | duration in ms (empty = 200) | vibration feedback, max 5000 ms |

**Sounds:** pick the folder under *Settings → Sounds*. The app only gets access to that
folder. Subfolders are separated with `/`, `http…` URLs are streamed. Without a selection
the app uses `Android/data/de.kewl.fullscreendy/files/sounds`.

## FHEM configuration

Requires an `MQTT2_SERVER`, or an `MQTT2_CLIENT` connected to your broker. With
`autocreate`, FHEM creates the `MQTT2_DEVICE` on the first message. Manually:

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

Add the set commands yourself (replace `fullscreendy` with your device name):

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

`$EVTPART1` only takes the first word. For `say`, the Perl expression passes on the whole
sentence.

Examples:

```
# Light on when motion is detected
define n_hall_light notify tablet1:motion:.on set HallLight on

# Play a doorbell sound (file in the sound folder)
set MQTT2_Broker publish fhem/tablet/tablet1/cmd/mediaplay doorbell.mp3
```

## Behavior and display settings

- **Pull down to reload** only triggers when the pull starts at the top of the page.
- **Motion sensitivity:** lower it if changing light wakes the screen. Even brightness
  changes are already filtered out.
- **Test indicators:** a green dot and a short vibration show each motion or sound detection.
- **Screen dimming** (default 60 s, 0 = never) puts a black overlay over the dashboard. The
  screen stays on, so camera and microphone can still wake it.
- **Turn screen off** (default 0 = never) really switches it off. After that only touch, the
  power button or `cmd/screen on` wake it, not motion.
- **Periodic reload** (default 6 h, 0 = off) frees WebView memory that grows over days.

## JavaScript interface

Android's WebView has no `speechSynthesis`. Dashboards can use this instead:

```js
fullscreendy.textToSpeech("The basement is too cold");  // speaks via Android TTS
fullscreendy.stopSpeech();
fullscreendy.getVersion();                              // e.g. "0.4.6"
```

Text-to-speech must be enabled under *Settings → Behavior* and uses the system language.

**Microphone in the dashboard:** select *Voice control in dashboard* under *Settings →
Behavior → Microphone*. The dashboard must be served over HTTPS. Wake on sound cannot be
used at the same time.

[`tools/`](tools/README.md) contains a patch for the FHEM script
[VoiceControl](https://wiki.fhem.de/wiki/FHEMWEB/VoiceControl:_Web-STT_%26_Hardware-Wakeword)
and a diagnostic panel for the browser's speech APIs.

## Known limitations

- `cmd/unlock` cannot bypass a lock screen secured with a PIN or pattern.
- After a boot, camera and microphone only start once the app has been in the foreground.
- Autostart does not work reliably on every manufacturer's devices.
- Self-signed certificates are not supported for the MQTT broker.
- Android's green camera indicator stays visible while motion detection is on.

## Troubleshooting

If the app disappears after hours of operation, disable battery optimization, allow
*Display over other apps* and keep the periodic reload on.

- The MQTT reading `lastExit` gives the reason of the last process exit, e.g. `CRASH`,
  `ANR` or `LOW_MEMORY`.
- Log file with memory usage and crash traces (via `adb pull`):
  `Android/data/de.kewl.fullscreendy/files/logs/app.log`

## Updates

The app never installs updates itself. *About* checks `api.github.com` for a new release
when you tap *Check for updates*. An automatic check can be enabled under *System* and is
off by default. Apart from that, the app only connects to your dashboard and broker.

## Build

Requires Android SDK 37.2 and JDK 17.

```bash
./gradlew assembleDebug                  # app/build/outputs/apk/debug/
./gradlew assembleRelease                # signed release (needs keystore.properties)
./gradlew assembleDev -PdevNum=1         # pre-release build, version 0.x.y-dev.1
```

Without `keystore.properties` the release APK is unsigned. GitHub and F-Droid use the same
build, see [`fdroid/README.md`](fdroid/README.md).

### Architecture

```
MainActivity ──── WebView (fullscreen dashboard) + menu/overlay/brightness
      ▲  KioskBus (commands)
      │
KioskService (foreground) ── MqttManager (Paho, auto-reconnect, last will)
      ├── BatteryMonitor   → …/battery, …/charging, …
      ├── TtsManager       ← …/cmd/tts
      ├── MediaManager     ← …/cmd/mediaplay
      ├── SoundDetector    → wakes (AudioRecord, loudness)
      └── MotionDetector   → …/motion, …/presence (CameraX, light-compensated)
```

## License

[MIT](LICENSE) © Glenn-Dandy. Bundled libraries keep their own licenses.
