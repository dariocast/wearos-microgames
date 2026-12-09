# Arcane Dungeon (Wear OS)

Standalone Wear OS turn-based monster-catching dungeon crawler (`minSdk 30`, `targetSdk 35`, `compileSdk 36`), pensato per display OLED circolari (Pixel Watch 4) con supporto corona rotante, feedback aptico, persistenza per turno in DataStore e Tile di avvio rapido.

---

## 1. Installazione su Pixel Watch 4 via ADB Wi-Fi / Installation via ADB Wi-Fi

### Abilita il debug wireless sull'orologio / Enable Wireless Debugging
1. **Impostazioni → Sistema → Info → Numero build**: tocca 7 volte per sbloccare le Opzioni sviluppatore.
2. **Impostazioni → Opzioni sviluppatore**: attiva **Debug ADB** e **Debug wireless**.
3. Assicurati che Mac/PC e Pixel Watch 4 siano sulla stessa rete Wi-Fi.

### Pairing e connessione / Pair & Connect
```bash
# 1. Pairing iniziale (usa IP:PORTA e codice a 6 cifre mostrati in "Debug wireless -> Associa nuovo dispositivo")
adb pair <WATCH_IP>:<PAIR_PORT>
# Inserisci il pairing code quando richiesto

# 2. Connessione alla porta di debug mostrata nella schermata principale di "Debug wireless"
adb connect <WATCH_IP>:<DEBUG_PORT>

# 3. Verifica che il dispositivo risulti online
adb devices
```

### Build & Installazione Release / Release Build & Install
```bash
cd arcane-dungeon

# Build e test (modalità online predefinita, R8 abilitato su release)
./gradlew testDebugUnitTest assembleDebug assembleRelease

# Modalità offline (esclude lintVitalRelease se lint-gradle non è nella cache locale)
./gradlew testDebugUnitTest assembleDebug assembleRelease -x lintVitalRelease --offline
```

#### Firma APK e installazione su Pixel Watch 4 / Release Signing & Install
`app/build.gradle.kts` non include una `signingConfig` release predefinita: un APK release non firmato (`app-release-unsigned.apk`) non può essere installato via ADB. Prima di eseguire `./gradlew installRelease`, scegli una delle seguenti opzioni:

1. **Keystore locale (consigliato per build release permanenti)**: genera una keystore con `keytool -genkey -v -keystore release.keystore -alias arcane -keyalg RSA -keysize 2048 -validity 10000` (non committare il file `.keystore`) e configura `signingConfigs` in `app/build.gradle.kts`:
   ```kotlin
   signingConfigs {
       create("release") {
           storeFile = file(System.getenv("KEYSTORE_PATH") ?: "release.keystore")
           storePassword = System.getenv("KEYSTORE_PASSWORD")
           keyAlias = System.getenv("KEY_ALIAS")
           keyPassword = System.getenv("KEY_PASSWORD")
       }
   }
   buildTypes {
       release {
           signingConfig = signingConfigs.getByName("release")
           ...
       }
   }
   ```
2. **Firma debug temporanea per sideloading ADB personale**: in `app/build.gradle.kts`, dentro `buildTypes { release { ... } }`, imposta temporaneamente `signingConfig = signingConfigs.getByName("debug")`.

Una volta configurata la firma in `app/build.gradle.kts`, installa la build release su Pixel Watch 4 connesso via ADB:
```bash
./gradlew installRelease
# Oppure offline (se lint-gradle non è in cache):
./gradlew installRelease -x lintVitalRelease --offline
```

Per test rapidi senza modificare `app/build.gradle.kts`, puoi installare direttamente la build debug (già firmata con la debug keystore locale):
```bash
./gradlew installDebug
# Oppure offline:
./gradlew installDebug --offline
```

---

## 2. Aggiungere o sostituire personaggi e sprite / Adding Characters & Regenerating Sprites

Tutti i personaggi e gli sprite seguono il manifest dichiarato in `app/src/main/assets/catalog.json` e sono elaborati con scaling `nearest-neighbor` a pixel netti per render OLED.

### Struttura degli asset / Asset Layout
- `app/src/main/assets/catalog.json`: catalogo personaggi (`id`, `name`, `school`, `rarity`, `spriteBase`, `baseHp`/`Atk`/`Def`/`Spd`, `basicMoveName`, `specialMoveName`, `specialMultiplier`, `minFloor`, `maxFloor`, `isBoss`, `lore`).
- `art/raw/`: sorgenti ad alta risoluzione o raw PNG con sfondo uniforme (es. magenta `#FF00FF` o angoli uniformi) e `ic_launcher_source.png` (512×512).
- `app/src/main/assets/sprites/`: sprite finali trasparenti (`32×32` per eroi/mostri, `48×48` per i boss; per `rarity == "STARTER"` sono richiesti anche `<spriteBase>_r2.png` e `<spriteBase>_r3.png`).
- `app/src/main/assets/icons/`: 11 icone UI `16×16` (`school_*.png`, `action_*.png`, `icon_rune.png`, `icon_elixir.png`).

### Aggiungere o aggiornare uno sprite / Adding or Replacing a Sprite
1. Posiziona il file sorgente `<spriteBase>.png` in `art/raw/` (e `<spriteBase>_r2.png`, `<spriteBase>_r3.png` se `rarity` è `"STARTER"`).
2. Aggiungi o aggiorna la voce corrispondente in `app/src/main/assets/catalog.json` (assicurandoti che `school` sia uno tra `FLAME`, `FROST`, `NATURE`, `STORM`, `SHADOW`).
3. Rigenera gli sprite e le mipmap launcher con:
   ```bash
   uv run --python 3.12 --with pillow python tools/process_sprites.py
   ```
   (`process_sprites.py` rimuove lo sfondo dagli angoli, applica defringe magenta, impone alfa binario, centra e ridimensiona a `32×32` o `48×48` con filtro `NEAREST`).
4. Verifica integrità, dimensioni, alfa binario e assenza di file orfani:
   ```bash
   uv run --python 3.12 --with pillow python tools/audit_assets.py
   ```
   Nota: `tools/audit_assets.py` e `CatalogSchemaTest` verificano attualmente esattamente 15 personaggi (3 starter + 3 boss) e 21 sprite; se espandi il numero di personaggi oltre i 15 base, aggiorna di conseguenza il conteggio atteso nei due audit.
