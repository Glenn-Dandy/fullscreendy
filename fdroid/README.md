# F-Droid

[`de.kewl.fullscreendy.yml`](de.kewl.fullscreendy.yml) ist das Rezept für
[fdroiddata](https://gitlab.com/fdroid/fdroiddata), dort unter
`metadata/de.kewl.fullscreendy.yml`.

GitHub und F-Droid nutzen denselben Build:

```bash
./gradlew assembleRelease   # ohne keystore.properties: unsigniert, wie beim Buildserver
```

## Reproducible Builds

`dependenciesInfo` und `vcsInfo` sind abgeschaltet, damit der Build byte-identisch ist.
F-Droid vergleicht ihn mit dem APK aus dem GitHub-Release (`Binaries:`) und prüft dessen
Zertifikat (`AllowedAPKSigningKeys:`).

## Neue Version

1. Store-Changelog anlegen, siehe [`../fastlane/README.md`](../fastlane/README.md).
2. Version taggen und das signierte APK ins GitHub-Release laden.
3. Im Rezept Version, `versionCode` und den vollen Commit-Hash eintragen, nicht den Tag:
   ```bash
   git rev-list -n1 vX.Y.Z
   ```

Neue stabile Tags erkennt F-Droid über `UpdateCheckMode`. `-dev.N`-Tags werden ignoriert.
