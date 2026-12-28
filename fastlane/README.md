# Fastlane-Metadaten (F-Droid)

F-Droid liest die Store-Texte aus dem getaggten Commit. Änderungen erscheinen erst mit dem
nächsten stabilen Tag.

```
fastlane/metadata/android/<locale>/
├── title.txt              max. 30 Zeichen
├── short_description.txt  max. 80 Zeichen
├── full_description.txt   max. 4000 Zeichen, erlaubt <b> <i> <u> <br> <ul> <li> <a>
├── changelogs/<versionCode>.txt   max. 500 Zeichen, eine Datei je Release
└── images/phoneScreenshots/       1.png, 2.png, …
```

Gepflegt sind `en-US` und `de-DE`. Screenshots dürfen keine Zugangsdaten, Tokens oder
internen Adressen zeigen.
