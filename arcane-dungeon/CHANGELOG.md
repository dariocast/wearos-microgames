# Changelog — Arcane Dungeon (Wear OS)

Tutte le modifiche rilevanti a **Arcane Dungeon** (`xyz.dariocast.arcanedungeon`) sono documentate in questo file, in formato ispirato a [Keep a Changelog](https://keepachangelog.com/it/1.1.0/).

---

## [Unreleased] - Target `1.1` (`versionCode 2`)

### Correzioni
- **Conformità Google Play *Watch shapes* (display circolari Wear OS)**:
  - `RotaryArcMenu`: ricalibrate dimensioni (`28dp` su schermi `< 210dp`, `32dp` su schermi più ampi), spaziatura, sollevamento ad arco (`outerLift` `15dp`/`18dp`) e posizione dei badge inferiori (`1dp`) affinché tutti i 4 pulsanti e relativi badge restino interamente dentro il cerchio del display con margine di sicurezza verificato da `RotaryArcLayoutMathTest` (`192dp`–`240dp`).
  - `BattleScreen`: aumentati gli inset circolari in alto (`P1 ...`), ai lati e in basso, con sprite e barra centrale compatti su smartwatch `< 210dp`.
  - `AltarScreen`: migrata a `ScreenScaffold` + `ScalingLazyColumn` + `ScrollIndicator` per evitare tagli su display piccoli o con font più grandi.

---

## [1.0] - 2026-12-10 (`versionCode 1`)

Prima release ufficiale standalone per **Wear OS**, pubblicata su Google Play Store.

### Funzionalità principali
- **Motore RPG tattico a turni offline-first**: salvataggio automatico a ogni singolo turno tramite Jetpack DataStore (`xyz.dariocast.arcanedungeon`), progettato per sessioni brevi sul polso senza dipendenze da smartphone o rete.
- **15 personaggi originali & 3 Starter evolutivi**: progressione `Lv 1–50` con 3 Ranghi di Ascensione (`Novizio`, `Adepto` al Lv 10, `Arcimago` al Lv 25) e infusione Essenza dai duplicati (`+XP` e bonus permanente `+Legame` fino a `+20%`).
- **5 Scuole Magiche & strategia live**: ciclo elementale `Fiamma > Natura > Tempesta > Gelo > Fiamma` (`×1.5` efficace / `×0.7` resistente) + `Ombra` (`×1.5` su `Ombra`), indicatore live `▲x1.5`/`▼x0.7` e telegrafo `!` sulle mosse speciali nemiche.
- **3 Biomi, Boss, Altari & Abisso Infinito**: boss ai piani `5`, `10` e `15` con checkpoint permanenti al Campo Base (`P1`, `P6`, `P11`, `P16`), Altari Arcani e modalità **Abisso Infinito** dal Piano `16+`.
- **UI OLED circolare & controlli aptici**: menu ad arco controllabile da corona rotante con feedback aptico, flash elementali su hit e pacing dei turni calibrato per schermi Pixel Watch.
- **Onboarding, Guida `?` e Tile rapido**: tutorial interattivo in 4 step al primo avvio, guida alle regole accessibile in qualsiasi momento (`?`) e `DungeonTileService` per avviare subito la partita dal carosello Wear OS.
- **Asset & distribuzione Play Store**: icona adattiva full-bleed `108dp`, R8/ProGuard su build `release`, Privacy Policy bilingue per GitHub Pages e asset completi dello Store (`icon-512.png`, `feature-graphic-1024x500.png`, 6 screenshot `480×480` su Pixel Watch 4).
