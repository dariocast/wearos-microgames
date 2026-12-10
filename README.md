# Wear OS Microgames

Raccolta di microgame **standalone, offline-first** progettati per smartwatch **Wear OS** (ottimizzati per **Google Pixel Watch 4**, display OLED circolare, corona rotante con feedback aptico e sessioni brevi).

Ogni sottocartella in questo repository è un **progetto Android/Wear OS indipendente**, con il proprio `gradlew`, la propria documentazione e un APK dedicato senza alcuna dipendenza da smartphone companion, rete o sensori biometrici.

---

## Elenco cartelle e giochi / Folders & Games

| Cartella | Gioco | Genere & Meccanica | Controlli | Stato | Documentazione |
|---|---|---|---|---|---|
| [`arcane-dungeon/`](arcane-dungeon/) | **Arcane Dungeon** | RPG tattico a turni & collezione creature fantasy-medievali (15 personaggi, 5 scuole magiche, biomi, boss e Abisso Infinito) | Corona rotante + tap + aptica | v1 giocabile (testato su Pixel Watch 4) | [`arcane-dungeon/README.md`](arcane-dungeon/README.md) |

> *Progetti futuri in cantiere (ciascuno vivrà nella propria cartella autonoma): arcade circolari e puzzle aptici pensati per la corona del Pixel Watch.*

---

## Struttura del repository / Repository Layout

```text
wearos-microgames/
├── .gitignore                 # Regole globali per Gradle, Android, keystore, Python e IDE
├── README.md                  # Indice principale del repository e linee guida
├── docs/                      # Pagina GitHub Pages (index.html e privacy.html bilingue IT/EN)
└── arcane-dungeon/            # Progetto standalone: Arcane Dungeon (Wear OS)
    ├── README.md              # Guida dedicata al gioco, deploy ADB Wi-Fi e pipeline sprite
    ├── keystore.properties.example # Template locale (git-ignored) per firma Play Store
    ├── app/                   # Codice Kotlin/Compose, risorse adaptive e asset catalog/sprite
    ├── art/raw/               # Sorgenti pixel art originali
    ├── tools/                 # Script Python/Pillow per processing, store assets e audit
    └── docs/
        ├── store/             # Materiale Play Store (icona 512, feature graphic, screenshot 1:1, listing.md)
        └── superpowers/       # Design doc e piano di implementazione
```

---

## Requisiti e deploy rapido su Wear OS (ADB Wi-Fi)

- **JDK**: OpenJDK 21
- **Android SDK**: `compileSdk 36` (`minSdk 30` / Wear OS 3+)
- **Python (opzionale per asset pixel art)**: `uv` + Python 3.12 + Pillow

Ogni gioco si compila e si installa entrando nella relativa cartella:

```bash
# 1. Collega lo smartwatch via Debug wireless
adb pair <WATCH_IP>:<PAIR_PORT> <PAIRING_CODE>
adb connect <WATCH_IP>:<DEBUG_PORT>
adb devices -l

# 2. Compila, testa e installa la build release con R8 abilitato
cd <cartella-gioco>
./gradlew testDebugUnitTest installRelease
```

Consulta il `README.md` all'interno di ciascuna cartella per dettagli su firma release, build offline e personalizzazione asset.

---

## Convenzioni per aggiungere un nuovo microgame

1. Crea una nuova cartella autonoma sotto la root (es. `wearos-microgames/<nome-gioco>/`) con il proprio Gradle wrapper (`gradlew`).
2. Includi un `README.md` dedicato dentro la sottocartella e aggiorna la tabella **Elenco cartelle e giochi** in questo file.
3. Mantieni `com.google.android.wearable.standalone = true` e `FilterQuality.None` per eventuale pixel art su sfondo OLED `#000000`.
