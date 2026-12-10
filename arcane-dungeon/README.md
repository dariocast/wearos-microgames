# Arcane Dungeon (Wear OS)

Microgame RPG tattico a turni e collezione di creature/personaggi per smartwatch **Wear OS** (`minSdk 30`, `targetSdk 35`, `compileSdk 36`), progettato per display OLED circolari (**Google Pixel Watch 4**). Funziona 100% **standalone e offline-first**, con controlli a una mano tramite **corona rotante aptica**, salvataggio automatico a ogni singolo turno su `DataStore` e **Tile** di lancio rapido.

---

## Caratteristiche principali / Features

- **Combattimento a turni "stealth-friendly"**: gioca 2 mosse nei tempi morti, abbassa il polso e riprendi dallo stesso turno senza perdere nulla.
- **15 personaggi originali & 3 Starter evolutivi**: world-building fantasy-medievale magico con 21 sprite pixel art (`32×32` e `48×48` per i Boss) + 11 icone `16×16` renderizzati con `FilterQuality.None` su nero OLED (`#000000`).
- **5 Scuole Magiche & indicatore live**: `Fiamma > Natura > Tempesta > Gelo > Fiamma` (`×1.5` efficace / `×0.7` resistente) + `Ombra` (`×1.5` su `Ombra`), con badge live `▲x1.5` / `▼x0.7` in battaglia e telegrafo `!` sulle mosse speciali nemiche.
- **Crescita persistente**: XP a ogni scontro (100% attivo, 40% panchina), barra XP e popup `LEVEL UP!` in tempo reale, 3 Ranghi di Ascensione (`Novizio`, `Adepto` Lv 10, `Arcimago` Lv 25) e infusione **Essenza** sui duplicati (`+XP` e `+Legame` permanente).
- **Dungeon a Biomi + Abisso Infinito**: 3 biomi da 5 piani con Boss ai piani `5`, `10`, `15` (checkpoint permanenti `P1`, `P6`, `P11`, `P16`), **Altari** al Piano 3 e post-Boss, più **Abisso Infinito** dal Piano `16+`.
- **Onboarding & Guida `?`**: tutorial interattivo in 4 step al primo avvio e pulsante **`?`** sempre accessibile in Battaglia, Campo Base e schermata Starter.
- **Wear OS Adaptive Icon & Tile**: icona adattiva circolare full-bleed senza bordi bianchi legacy e `DungeonTileService` per avviare subito la partita dal carosello dell'orologio.

---

## Struttura del progetto / Project Layout

```text
arcane-dungeon/
├── app/
│   ├── build.gradle.kts              # Configurazione Wear OS Compose, R8 release e firma
│   ├── proguard-rules.pro            # Keep rules per kotlinx.serialization e modelli dominio
│   └── src/main/
│       ├── assets/
│       │   ├── catalog.json          # Roster data-driven (15 personaggi, stats, mosse, lore)
│       │   ├── sprites/*.png         # 21 sprite pixel art (32x32 e 48x48 boss)
│       │   └── icons/*.png           # 11 icone UI/scuole/risorse (16x16)
│       ├── res/mipmap-*/             # Icona Adaptive Wear OS (108dp foreground + #0A0812 bg)
│       └── java/com/wearos/arcanedungeon/
│           ├── domain/               # Motore di gioco puro Kotlin (testato su JVM)
│           ├── data/                 # CatalogRepository, SaveRepository (DataStore), SpriteRepository
│           ├── ui/                   # Theme OLED, haptics, Canvas PixelSprite, RotaryArcMenu, 6 schermate + Tutorial/Guida
│           └── tile/                 # DungeonTileService (Wear OS Tile)
├── art/raw/                          # Sorgenti pixel art originali ad alta risoluzione (fuori dall'APK)
├── tools/                            # Script Python/Pillow: process_sprites, generate_store_assets, audit_assets
└── docs/
    ├── store/                        # Materiali Play Store: icona 512x512, feature graphic 1024x500, screenshot 480x480, listing.md
    └── superpowers/                  # Documento di design e piano di implementazione
```

> **Google Play Store & Privacy Policy**: consulta [`docs/store/listing.md`](docs/store/listing.md) per i testi pronti e gli asset grafici, e [`../docs/privacy.html`](../docs/privacy.html) per l'informativa bilingue pronta per GitHub Pages (`/docs`).

---

## 1. Installazione su Pixel Watch 4 via ADB Wi-Fi / Installation via ADB Wi-Fi

### Abilita il debug wireless sull'orologio / Enable Wireless Debugging
1. **Impostazioni → Sistema → Info → Numero build**: tocca 7 volte per sbloccare le Opzioni sviluppatore.
2. **Impostazioni → Opzioni sviluppatore**: attiva **Debug ADB** e **Debug wireless**.
3. Assicurati che Mac/PC e Pixel Watch 4 siano sulla stessa rete Wi-Fi (se il pairing si interrompe su Wear OS, disattiva temporaneamente il Bluetooth sull'orologio o mettilo in carica e tieni aperto il popup di pairing).

### Pairing e connessione / Pair & Connect
```bash
# 1. Pairing iniziale (passa porta e codice a 6 cifre inline mentre il popup è visibile)
adb pair <WATCH_IP>:<PAIR_PORT> <PAIRING_CODE>

# 2. Connessione alla porta di debug mostrata nella schermata principale di "Debug wireless"
adb connect <WATCH_IP>:<DEBUG_PORT>

# 3. Verifica che il dispositivo risulti online
adb devices -l
```

### Build, Test & Installazione Release / Build, Tests & Release Install
```bash
cd arcane-dungeon

# Build e test (modalità online predefinita, R8 abilitato su release)
./gradlew testDebugUnitTest assembleDebug assembleRelease

# Modalità offline (esclude lintVitalRelease se lint-gradle non è nella cache locale)
./gradlew testDebugUnitTest assembleDebug assembleRelease -x lintVitalRelease --offline
```

#### Firma Release, Play Store `.aab` e installazione su Pixel Watch 4 / Release Signing, Play Store `.aab` & Sideload
L'`applicationId` configurato per la distribuzione è **`xyz.dariocast.arcanedungeon`** (con `namespace = "com.wearos.arcanedungeon"`).

1. **Configura la firma Play Store** (scegli una delle due opzioni, senza mai committare credenziali):
   - **File locale git-ignored**: copia [`keystore.properties.example`](keystore.properties.example) in `arcane-dungeon/keystore.properties` e compila `storePassword`, `keyAlias` e `keyPassword` (`storeFile` punta già a `~/keystores/keystore.jks`).
   - **Variabili d'ambiente**: esporta `KEYSTORE_FILE` (default `~/keystores/keystore.jks`), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
2. **Genera l'App Bundle (`.aab`) per Google Play Store** (online per includere `lintVitalRelease`):
   ```bash
   cd arcane-dungeon
   ./gradlew bundleRelease
   # Output: app/build/outputs/bundle/release/app-release.aab
   ```
3. **Sideload rapido su Pixel Watch 4 con R8**:
   ```bash
   # Con release signing configurata (keystore.properties o env vars):
   ./gradlew installRelease -x lintVitalRelease --offline
   # Oppure con firma debug locale solo per test ADB rapido:
   ./gradlew installRelease -PlocalDebugSign=true -x lintVitalRelease --offline

   # Avvia l'app sull'orologio:
   adb shell am start -n xyz.dariocast.arcanedungeon/com.wearos.arcanedungeon.MainActivity
   ```

---

## 2. Aggiungere o sostituire personaggi e sprite / Adding Characters & Regenerating Sprites

Tutti i personaggi e gli sprite seguono il manifest dichiarato in `app/src/main/assets/catalog.json` e sono elaborati con scaling `nearest-neighbor` a pixel netti per render OLED.

### Aggiungere o aggiornare uno sprite / Adding or Replacing a Sprite
1. Posiziona il file sorgente `<spriteBase>.png` in `art/raw/` su sfondo uniforme (es. magenta `#FF00FF`; includi `<spriteBase>_r2.png` e `<spriteBase>_r3.png` se `rarity` è `"STARTER"`).
2. Aggiungi o aggiorna la voce corrispondente in `app/src/main/assets/catalog.json` (`school`: `FLAME`, `FROST`, `NATURE`, `STORM`, `SHADOW`).
3. Rigenera gli sprite e le mipmap adaptive launcher con:
   ```bash
   uv run --python 3.12 --with pillow python tools/process_sprites.py
   ```
4. Verifica test Python, integrità pixel/trasparenza di tutti i 33 asset e unit test Kotlin:
   ```bash
   uv run --python 3.12 --with pillow --with pytest pytest tools/test_process_sprites.py -v
   uv run --python 3.12 --with pillow python tools/audit_assets.py
   ./gradlew testDebugUnitTest --offline
   ```
   *(Nota: `tools/audit_assets.py` e `CatalogSchemaTest` verificano attualmente i 15 personaggi base e i 21 sprite; se espandi il roster oltre i 15, aggiorna i conteggi attesi in entrambi.)*
