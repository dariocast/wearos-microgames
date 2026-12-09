# Arcane Dungeon (nome provvisorio) — Design Document

> **Data**: 2026-12-08 *(Aggiornato: 2026-12-09)*  
> **Target hardware**: Google Pixel Watch 4 (Wear OS 5+, schermo circolare OLED, corona rotante con feedback aptico)  
> **Workspace progetto**: `wearos-microgames/arcane-dungeon/` (progetto Android/Wear OS indipendente sotto la root contenitore `wearos-microgames/`)  
> **Package provvisorio**: `com.wearos.arcanedungeon`

---

## 1. Intento e Perché (Intent & Why)

**Arcane Dungeon** è un microgame RPG tattico a turni e collezione di creature/personaggi per smartwatch Wear OS, pensato per i tempi morti e le situazioni "stealth" (es. riunioni noiose, attese senza telefono).

- **Sessioni elastiche**: grazie al combattimento a turni puri e al salvataggio atomico a ogni singolo turno, puoi giocare 2 mosse, abbassare il polso e riprendere 10 minuti dopo esattamente da dove avevi lasciato — oppure fare una run continua da 5–10 minuti.
- **Doppio motore di gioco**: unisce **collezione e crescita persistente di molti personaggi** (cattura/vincolo stile Pokémon, livelli, ranghi di ascensione e Grimorio permanente) con la **progressione tattica di un dungeon a piani** (biomi, boss, checkpoint sbloccabili).
- **Ambientazione**: mondo **fantasy-medievale magico originale** (apprendisti, alchimisti, guardiani runici, bestie incantate, segrete di un'antica accademia e foreste proibite). **Zero nomi propri o riferimenti protetti da copyright.**
- **Stile visivo**: Pixel art retro su nero OLED assoluto (`#000000`) per massima leggibilità, resa cromatica sul display AMOLED del Pixel Watch 4 e basso consumo energetico.

---

## 2. Obiettivi, Non-Obiettivi e Anti-Obiettivi

### Obiettivi (Goals)
- **Avvio e ripresa istantanei**: se è presente una run attiva, l'app si apre direttamente sul turno di combattimento pronto per ricevere input da corona o tap.
- **Controlli naturali a una mano**: selezione azioni tramite **corona rotante** con scatti aptici distinti + **tap** per confermare (con supporto anche al tap diretto sui bottoni dell'arco).
- **Pixel art nitida**: rendering tramite `Canvas` Compose e `FilterQuality.None` (nearest-neighbor puro, zero sfocatura da scaling).
- **Pipeline asset data-driven**: personaggi, stats, mosse e percorsi sprite sono definiti in `assets/catalog.json` con sprite e icone pixel art generati direttamente in Antigravity in `assets/sprites/` e `assets/icons/` (sempre sostituibili o estendibili in futuro senza toccare codice Kotlin).
- **Persistenza affidabile**: salvataggio automatico atomico dopo ogni turno su `DataStore`.
- **Tile Wear OS opzionale**: riquadro di lancio rapido sul carosello dell'orologio (zero sensori o permessi).

### Non-Obiettivi (Non-Goals v1)
- Nessuna app companion su smartphone: app 100% **standalone e offline-first**.
- Nessuna funzionalità online, cloud save, account o multiplayer.
- Nessun uso di sensori passi / Health Services / Complicazione legata ai passi (scelta esplicita: il gioco vive solo quando lo apri).
- Nessun audio/musica (pensato per contesto discreto/riunioni; tutto il feedback è visivo e aptico).
- Nessun hub multi-gioco nell'APK (`wearos-microgames/` è solo la cartella root che contiene progetti separati, ciascuno col proprio progetto Gradle e APK).
- Nessuna esplorazione libera su mappa/griglia 2D: la progressione è stanza-su-stanza / piano-su-piano.

### Anti-Obiettivi (Anti-Goals)
- Perdere il turno corrente o la run se lo schermo va in ambient/sleep o il processo Android viene terminato in background.
- Sprite pixel art sfocati da bilinear filtering.
- Testi troppo piccoli, target touch stretti o elementi tagliati lungo i bordi del quadrante tondo.
- Lag dell'interfaccia (test di fluidità sempre in build `release`, mai valutare le performance dalla build `debug`).
- Corona troppo sensibile che salta 2–3 azioni a ogni micro-rotazione.
- Catalogo personaggi cablato (hardcoded) nel codice sorgente anziché letto da JSON + PNG esterni.

---

## 3. Vincoli & Ambiente Tecnico

- **Dispositivo di riferimento**: Pixel Watch 4 (Wear OS 5+, schermo rotondo OLED, corona fisica rotante + motore aptico).
- **Configurazione SDK**:
  - `minSdk = 30` (Wear OS 3+)
  - `compileSdk = 36`
  - `targetSdk = 35` (o `36`)
  - JDK 21 (OpenJDK 21 disponibile in locale), Android SDK già presente in `/Users/dariocastellano/development/Android/sdk`.
- **Deploy & Verifica**: installazione e test su Pixel Watch 4 via **ADB Wi-Fi**, verificando prestazioni e fluidità sempre in **build `release`**.
- **Struttura cartelle**:
  - Root contenitore: `wearos-microgames/`
  - Questo progetto: `wearos-microgames/arcane-dungeon/` (Gradle root del singolo gioco, totalmente autonomo).

---

## 4. Approcci Valutati e Scelta

| Approccio | Descrizione | Pro | Contro / Perché scelto o scartato |
|---|---|---|---|
| **Approccio A (Scelto)** | App Wear OS dedicata in **Kotlin + Compose for Wear OS** (`compose-foundation` + `compose-material3`), `Canvas` pixel-perfect (`FilterQuality.None`), catalogo data-driven (`JSON` + PNG in `assets/`), `DataStore` + `kotlinx.serialization`. | APK leggero, avvio istantaneo sul turno attivo, controllo nativo di `onRotaryScrollEvent`, aptica fine, `SwipeDismissableNavHost`, Tile e Zero overhead. | Riguarda solo questo gioco (coerente con la struttura `wearos-microgames/<gioco>/`). |
| **Approccio B (Scartato)** | App "Hub" `wearos-microgames` con launcher multi-gioco interno fin dal giorno 1. | Un solo APK sull'orologio. | Aggiunge un menu extra all'avvio nei tempi morti e mescola codice di giochi diversi; l'utente preferisce progetti separati per cartella. |
| **Approccio C (Scartato)** | Engine 2D cross-platform (Unity, Godot, LibGDX). | Tooling visuale generico. | Supporto scomodo/parziale per corona aptica, Wear OS Tiles, `SwipeDismissable`, tempi di avvio alti e APK pesanti su batteria da orologio. |

---

## 5. Design di Gioco e Meccaniche

### 5.1 Scuole di Magia (5 Tipi) *(scelta proposta)*
Sistema semplice, immediato da leggere anche tramite colore + piccola icona pixel art:
- **Anello elementale a 4 punte** (`×1.5` efficace, `×0.7` resistente):
  - `FLAME` (Fiamma — rosso/arancio) **>** `NATURE` (Natura — verde smeraldo) **>** `STORM` (Tempesta — giallo/oro) **>** `FROST` (Gelo — ciano/ghiaccio) **>** `FLAME`
- **5ª scuola**:
  - `SHADOW` (Ombra/Arcano — viola): neutrale (`×1.0`) contro le 4 elementali, `×1.5` reciproco contro `SHADOW`.

### 5.2 Squadra, Grimorio e Gestione Duplicati *(scelta proposta)*
- **Squadra attiva**: fino a **3 personaggi** (1 attivo in campo, gli altri 2 in panchina pronti allo scambio).
  - *Regola cattura e slot liberi (scelta di design proposta)*: se al momento di un `Sigillo` riuscito la squadra attiva ha **meno di 3 membri** (es. durante la prima run dopo aver scelto lo starter), la nuova creatura si unisce **immediatamente allo slot libero** in squadra (con HP pieni) per proseguire la run. Se la squadra ha già 3 membri, viene inviata al **Grimorio** al Campo Base.
- **Grimorio (Bestiario)**: conserva tutti i personaggi sbloccati al Campo Base per sempre, consultabili e intercambiabili tra le run.
- **Livello alla cattura** *(scelta di design proposta)*: ogni nuovo personaggio (non duplicato) entra nella tua collezione **al livello esatto del nemico incontrato su quel piano** (così le creature e i Boss catturati nei biomi avanzati sono subito utilizzabili in squadra senza dover ri-livellare dal Lv 1).
- **Gestione duplicati (Infusione di Essenza)**: per evitare di intasare la UI su uno schermo da ~45 mm con decine di copie identiche, vincolare un personaggio già posseduto **non crea un duplicato**, ma **infonde Essenza** nella copia esistente:
  - assegna **XP bonus immediati** a quel personaggio;
  - aumenta di `+1` il suo grado di **Legame** (piccolo bonus permanente alle stat base, es. `+2%` per copia fino a un tetto di `+20%` al Legame +10).

### 5.3 Livelli e Sistema di Ascensione ("Evoluzioni")
- **Livelli**: da `1` a `50`.
  - A fine scontro, il personaggio attivo riceve **100% XP**, gli altri membri della squadra in panchina ricevono **40% XP** (anche se esausti, o solo se vivi: da bilanciare in `GameBalance`, proposta: tutti i membri in squadra ricevono il 40% così nessuno resta indietro).
- **3 Ranghi di Ascensione** automatici al raggiungimento della soglia di livello:
  - **Rango 1 — Novizio**: `Lv 1–9`
  - **Rango 2 — Adepto**: `Lv 10–24` → bonus stat permanente (+20% circa rispetto al R1), potenziamento nome/moltiplicatore mossa Speciale, **aura pixel art** colorata attorno allo sprite.
  - **Rango 3 — Arcimago / Antico**: `Lv 25–50` → bonus stat cumulativo (+45% circa rispetto al R1), potenziamento massimo mossa Speciale, **aura doppia/runica** pixel art attorno allo sprite.
- **Sprite evoluto opzionale**:
  - Se in `assets/sprites/` è presente `<spriteBase>_r2.png` (o `_r3.png`), il gioco lo carica automaticamente al posto di `<spriteBase>.png` quando il personaggio raggiunge R2/R3.
  - Se manca, mantiene `<spriteBase>.png` potenziato dall'aura elementale di Rango. In questo modo puoi aggiungere tanti personaggi con 1 solo PNG ciascuno, e dare un vero cambio di aspetto (tipo evoluzione Pokémon) ai tuoi preferiti.

### 5.4 Struttura del Dungeon e Progressione
- **Biomi (15 piani strutturati) + Abisso Infinito**:
  - **Piani 1–5 — Segrete dell'Accademia**: apprendisti ribelli, tomi animati, gargoyle di pietra. **Boss Piano 5**.
  - **Piani 6–10 — Bosco Proibito**: spiriti silvestri, funghi alchemici, lupi runici. **Boss Piano 10**.
  - **Piani 11–15 — Torre delle Rune**: golem d'ambra, stregoni tempesta, cavalieri d'ombra. **Boss Piano 15**.
  - **Piano 16+ — Abisso Infinito**: rotazione di biomi con scaling continuo di livello e rarità degli incontri per la sfida a lungo termine.
- **Checkpoint permanenti**: sconfiggere il Boss di un bioma sblocca permanentemente l'ingresso diretto al bioma successivo (Piani **1**, **6**, **11**, **16**) selezionabile dal Campo Base.
- **Economia di Run**:
  - Alla partenza dal Campo Base: tutta la squadra parte al 100% HP, con **3 Rune di Vincolo** (cattura) e **2 Elisir** (cura 50% HP di un alleato vivo).
  - **Tra un piano e l'altro**: recupero passivo automatico di **15% HP** max a tutta la squadra viva + salvataggio immediato del nuovo piano. Le cariche `Speciale` (`0–3`) di ciascun membro restano memorizzate in `ActiveRunState` tra un piano e l'altro e durante gli scambi *(scelta di design proposta: premia la tattica di accumulare cariche prima di un Boss)*.
  - **Altare (scelta a 1 tap)**: al termine del **Piano 3** di ogni bioma (e subito dopo ogni **Boss** ai piani 5, 10, 15, ...), breve schermata di scelta a 1 tap:
    - `+2 Rune di Vincolo` **oppure** `Cura 50% tutta la squadra` (eventualmente resuscita un alleato esausto al 30% HP).
- **Sconfitta**: se tutti e 3 i membri della squadra scendono a 0 HP, la run termina ma **non si perde nulla di permanente** (XP, livelli, ranghi, nuovi personaggi vincolati, Essenza e checkpoint sbloccati restano salvati). Si torna al Campo Base.
- **Boss & Completamento tramite Sigillo**: i Boss di bioma sono **vincolabili quando scendono sotto il 30% HP** (con probabilità bilanciata più severa rispetto ai nemici normali, e rigiocabili ripetendo il bioma). **Vincolare con successo qualsiasi nemico (Boss inclusi) conta come superamento dello scontro** *(scelta di design proposta)*: assegna XP completi alla squadra, fa avanzare al piano successivo (o apre l'Altare) e, nel caso di un Boss, sblocca regolarmente il checkpoint del bioma successivo.

### 5.5 Combattimento a Turni, Layout Circolare & Feedback Aptico

```text
         ╭───────────────────╮
       ╱  Lv.7 Spettro [Ombra] ╲     ← Nemico (nome, liv, scuola, HP bar)
      │   [███████░░░░] 18/26 ! │     ← "!" quando il prossimo attacco è Speciale
      │          👾             │     ← Sprite 32×32 (FilterQuality.None)
      │                         │
      │      ⚔️ [CONFERMA]       │     ← Centro: info esito / Tap = conferma
      │                         │
      │          🧙             │     ← Tuo attivo + Aura Rango
      │   [██████████░] 24/28   │     ← HP bar + Carica Speciale: ●●○
       ╲  ⚔️   ✨   🔮   🔄    ╱     ← Arco 4 azioni (selezionate da corona)
         ╰───────────────────╯
```

**Le 4 Azioni dell'arco inferiore** (scorrimento tramite corona rotante con scatto aptico a ogni cambio voce, oppure tap diretto sull'icona):
1. **Attacca (`⚔️`)**: incantesimo base **elementale della scuola del personaggio** *(scelta di design proposta: applica `TypeChart` `×1.5` / `×0.7` fin dal turno 1)*; infligge danno moderato e genera **`+1` carica Speciale** (fino a max 3, persistenti in `ActiveRunState` anche tra scambi e piani).
2. **Speciale (`✨`)**: incantesimo potenziato della scuola elementale del personaggio (`specialMultiplier`); consuma **3 cariche** (mostrato disabilitato/attenuato con conteggio `1/3`, `2/3` finché non è carico).
3. **Sigillo (`🔮`)**: consuma **1 Runa di Vincolo** (se 0 rune, disabilitato); tenta di vincolare il nemico corrente. La probabilità aumenta drasticamente al calare degli HP nemici (con piccolo bonus di rarità inversa). Durante il tentativo, l'arena mostra un cerchio runico animato con **3 pulsazioni aptiche distinte** sul polso prima dell'esito (`Vincolato!` / `Sigillo spezzato!`). *(Nota: se il nemico è un Boss sopra il 30% HP, l'azione mostra un chiaro indicatore "HP > 30%" e non consuma la runa.)*
4. **Squadra / Cura (`🔄`)**: apre un overlay compatto con i 3 membri della squadra e gli Elisir disponibili:
   - Selezionare un compagno vivo **lo scambia in campo** (consuma il turno e conserva le cariche `Speciale` del personaggio sostituito; se il personaggio attivo è stato appena sconfitto, lo scambio forzato **non** fa perdere un turno extra di attacco al nemico oltre al normale turno).
   - Toccare **Elisir** su un compagno **vivo (`HP > 0`)** cura **50% HP** (consuma 1 Elisir e il turno). *Gli alleati esausti (`0 HP`) non possono usare Elisir in battaglia: si rianimano solo tramite Altare o al termine della run (scelta di design proposta).*

**Conferma dell'azione**:
- La corona sposta il cursore tra le 4 azioni (con soglia di accumulo pixel `rotaryAccumulator` calibrata per evitare salti accidentali tra voci).
- **Tap al centro** dell'arena (o secondo tap sull'azione già evidenziata) conferma e lancia il turno.

**Risoluzione del turno & AI Nemico**:
- **Comportamento nemico** *(scelta di design proposta)*: tutti i nemici (e i Boss) accumulano `+1` carica per ogni turno in cui attaccano; raggiunte **3 cariche**, al turno successivo lanciano il loro `Speciale` (mostrando un chiaro indicatore/telegrafo `!` vicino alla barra HP nemica così il giocatore può decidere se cambiare o curarsi).
- L'ordine di azione nel turno è determinato da `spd` (velocità effettiva al livello corrente; in caso di `Sigillo` o `Squadra/Cura`, l'azione del giocatore avviene per prima).
- Micro-animazioni su `Canvas` (~250–350 ms totali per azione, saltabili/veloci così il ritmo resta scattante): *lunge* verso il bersaglio, *shake* al colpo, numeri di danno colorati per efficacia (`×1.5` oro/rosso, `×0.7` grigio), flash del colore della scuola.
- Feedback aptico differenziato (via `VibrationEffect` / `LocalHapticFeedback`):
  - **Scatto corona**: micro-tick leggero (`CLOCK_TICK` / `TextHandleMove`).
  - **Colpo normale**: impulso breve secco.
  - **Super efficace (`×1.5`)**: doppio impulso rapido.
  - **Danno subito**: impulso sordo leggermente più lungo.
  - **Sigillo**: 3 battiti ritmati (`450ms` cad.) + conferma vibrante in caso di cattura riuscita (o breve vibrazione di rottura se fallisce).

### 5.6 Flusso Schermate & Navigazione
- Gestione navigazione tramite `SwipeDismissableNavHost` di Wear OS Compose:
  - **Primo avvio assoluto** (`hasStarter == false`): **`StarterScreen`** — presentazione rapida dei **3 apprendisti iniziali** (`Fiamma`, `Gelo`, `Natura`), scegli con corona/tap e parti subito al Piano 1.
  - **Avvii successivi**:
    - Se `activeRun != null` → apre **direttamente `BattleScreen`** sullo stato esatto salvato.
    - Se `activeRun == null` → apre **`BaseCampScreen`**.
  - **`BaseCampScreen`**: lista verticale Wear OS (`ScalingLazyColumn` / `TransformingLazyColumn` con `ScreenScaffold` + `ScrollIndicator`, supporto corona nativo):
    - Riepilogo squadra attiva (3 mini-sprite + livelli).
    - **`Scendi nel Dungeon`**: avvio immediato dall'ultimo checkpoint oppure selettore rapido tra i checkpoint sbloccati (`Piano 1`, `6`, `11`, `16`).
    - **`Squadra`** (`TeamScreen`): scegli i 3 slot tra tutti i personaggi nel Grimorio (tap su uno slot → scegli sostituto).
    - **`Grimorio`** (`GrimoireScreen`): lista di tutti i personaggi (scoperti e silhouette `?` per i mancanti), dettaglio con sprite, scuola, rango, legame, stat e lore breve.
  - **Uscita dal gioco**: swipe-to-dismiss dalla root chiude l'app in sicurezza (tutto è già salvato a ogni turno). In `BattleScreen`, per evitare uscite accidentali durante il tap, `SwipeDismissableNavHost` è configurato con `userSwipeEnabled = false` sul combattimento oppure richiede un pulsante discreto "Ritirati / Campo Base" nell'overlay `Squadra/Cura` per abbandonare volontariamente la run (con conferma a 1 tap), mentre il tasto fisico laterale/back di sistema mette in pausa salvando la run senza perderla! *(Scelta di design adottata per evitare swipe-to-dismiss accidentali in battaglia.)*

---

## 6. Pipeline Asset Pixel Art (Generazione in Antigravity & Art Manifest)

Tutti gli artwork pixel art di **Arcane Dungeon** (sprite dei personaggi, evoluzioni dei starter, icone HUD/scuole e icona launcher) vengono generati direttamente all'interno di Antigravity e preparati con una pipeline riproducibile, mantenendo comunque l'architettura data-driven così da poter aggiungere o sostituire qualsiasi sprite in seguito senza modificare il codice Kotlin.

### 6.1 Style Guide Unificata
- **Direzione artistica**: pixel art **16-bit / Game Boy Advance** fantasy-medievale magica (accademia arcana, segrete antiche, foreste incantate, zero riferimenti a IP protette).
- **Leggibilità su smartwatch**: silhouette netta e riconoscibile anche a colpo d'occhio su quadrante da ~45 mm, contorno scuro pulito, colori saturi ad alto contrasto pensati per risaltare su nero OLED assoluto (`#000000`).
- **Inquadratura**: posa frontale o leggero 3/4 tipica dei combattimenti RPG portatili, centrata con margine uniforme.

### 6.2 Workflow di Generazione & Post-Processing
1. **Generazione sorgenti (`art/raw/`)**: gli sprite vengono generati in Antigravity tramite `image-generator` su sfondo uniforme ad alto contrasto (chroma magenta `#FF00FF` o tinta unita netta rispetto al soggetto), salvando gli originali ad alta risoluzione fuori dall'APK in `arcane-dungeon/art/raw/`.
2. **Post-processing riproducibile (`tools/process_sprites.py`)**: script Python + Pillow che:
   - rimuove lo sfondo uniforme tramite flood-fill dagli angoli preservando i contorni scuri del personaggio;
   - ritaglia (auto-crop) e centra il soggetto in un riquadro quadrato con margine coerente;
   - ridimensiona con **nearest-neighbor puro** + soglia alfa binaria (zero semitrasparenze sporche o blur) alla risoluzione finale;
   - esporta nei percorsi di build dentro `app/src/main/assets/`.
3. **Risoluzioni target**:
   - **Personaggi normali & evoluzioni starter**: `32×32` px PNG RGBA trasparente (`app/src/main/assets/sprites/`).
   - **Boss di bioma (3 boss)**: `48×48` px PNG RGBA trasparente (maggiore presenza e dettaglio sul quadrante).
   - **Icone HUD, Scuole & Risorse**: `16×16` px PNG RGBA trasparente (`app/src/main/assets/icons/`, zero emoji di sistema in battaglia; realizzate via Antigravity o rifinite pixel-by-pixel via script per nitidezza assoluta a 16×16).
   - **Icona App Wear OS**: `512×512` px PNG (`art/raw/ic_launcher_source.png`, poi esportata nei `mipmap-*` Android dentro la safe-zone circolare).

### 6.3 Contratto File, Convenzione Nomi & Schema `catalog.json`
- **Directory sprite**: `arcane-dungeon/app/src/main/assets/sprites/`
- **Directory icone**: `arcane-dungeon/app/src/main/assets/icons/`
- **File catalogo**: `arcane-dungeon/app/src/main/assets/catalog.json`
- **Convenzione nomi sprite**:
  - `<spriteBase>.png` → sprite base (Rango 1, usato anche per R2/R3 se non esistono varianti).
  - `<spriteBase>_r2.png` *(opzionale)* → sprite evoluto Rango 2 (Lv 10+).
  - `<spriteBase>_r3.png` *(opzionale)* → sprite evoluto Rango 3 (Lv 25+).
- **Resilienza**: se un file PNG dichiarato nel JSON manca o è corrotto, `SpriteRepository` genera al volo uno **sprite pixel-art procedurale di fallback** 16×16 colorato in base alla scuola magica (nessun crash mai).

```json
{
  "version": 1,
  "characters": [
    {
      "id": "ember_apprentice",
      "name": "Apprendista della Brace",
      "school": "FLAME",
      "rarity": "STARTER",
      "spriteBase": "ember_apprentice",
      "baseHp": 28,
      "baseAtk": 9,
      "baseDef": 6,
      "baseSpd": 8,
      "basicMoveName": "Scintilla",
      "specialMoveName": "Pirosfera",
      "specialMultiplier": 1.85,
      "minFloor": 1,
      "maxFloor": 5,
      "isBoss": false,
      "lore": "Studente di prima cerchia capace di plasmare braci vive sul palmo."
    }
  ]
}
```
- Aggiungere un nuovo personaggio al gioco in futuro richiederà **solo**:
  1. Inserire `<spriteBase>.png` (e opzionali `_r2.png`, `_r3.png`) in `assets/sprites/`.
  2. Aggiungere l'oggetto JSON in `assets/catalog.json`.
  3. Ricompilare e deployare via ADB Wi-Fi.

---

### 6.4 Art Manifest Completo v1 (33 Artwork Totali)

#### A. Personaggi & Creature — 21 Sprite (`15` base + `6` evoluzioni Starter)

##### Bioma 1 — Segrete dell'Accademia (Piani 1–5)
| File | Nome in gioco | Scuola / Ruolo | Dim. | Brief Visivo |
|---|---|---|---|---|
| `ember_apprentice.png` | Apprendista della Brace | `FLAME` · Starter R1 | 32×32 | Tunica rosso scuro, cappuccio calato, piccola fiamma viva sul palmo |
| `ember_apprentice_r2.png` | Adepto della Brace | `FLAME` · Starter R2 | 32×32 | Mantello runico scarlatto, bastone da mago con braciere acceso |
| `ember_apprentice_r3.png` | Arcimago della Brace | `FLAME` · Starter R3 | 32×32 | Vesti dorate e mantello infuocato, corona di fiamme attorno al capo |
| `frost_apprentice.png` | Apprendista del Gelo | `FROST` · Starter R1 | 32×32 | Cappa azzurro ghiaccio, cristallo luminoso stretto in mano |
| `frost_apprentice_r2.png` | Adepto del Gelo | `FROST` · Starter R2 | 32×32 | Mantello bianco-ciano bordato d'argento, scettro di ghiaccio scolpito |
| `frost_apprentice_r3.png` | Arcimago del Gelo | `FROST` · Starter R3 | 32×32 | Vesti glaciali regali, frammenti di cristallo azzurro fluttuanti |
| `grove_apprentice.png` | Apprendista del Bosco | `NATURE` · Starter R1 | 32×32 | Mantello verde muschio con cappuccio, ramo germogliato in mano |
| `grove_apprentice_r2.png` | Adepto del Bosco | `NATURE` · Starter R2 | 32×32 | Mantello di foglie smeraldo, bastone fiorito con lanterna vitale |
| `grove_apprentice_r3.png` | Arcimago del Bosco | `NATURE` · Starter R3 | 32×32 | Druido arcano con corona di rami dorati e radici luminescenti |
| `living_tome.png` | Tomo Errante | `SHADOW` · Common | 32×32 | Grimorio antico in pelle viola aperto a mezz'aria con occhi runici luminosi |
| `stone_gargoyle.png` | Gargolla delle Segrete | `STORM` · Uncommon | 32×32 | Statua gotica alata di pietra grigia con crepe elettriche gialle |
| `cellar_alchemist_boss.png` | Alchimista delle Fiamme | `FLAME` · Boss Piano 5 | 48×48 | Maestro incappucciato con bandoliera di ampolle incandescenti e grande bastone-calderone ardente |

##### Bioma 2 — Bosco Proibito (Piani 6–10)
| File | Nome in gioco | Scuola / Ruolo | Dim. | Brief Visivo |
|---|---|---|---|---|
| `spore_imp.png` | Folletto delle Spore | `NATURE` · Common | 32×32 | Creatura silvestre agile con cappello a fungo verde-turchese luminescente |
| `mist_owl.png` | Gufo della Bruma | `FROST` · Common | 32×32 | Gufo magico dal piumaggio bianco-azzurro con runa celeste luminosa sulla fronte |
| `rune_wolf.png` | Lupo Runico | `STORM` · Uncommon | 32×32 | Lupo snello dal manto blu notte solcato da simboli runici gialli luminosi |
| `thorn_sentinel.png` | Sentinella di Rovi | `NATURE` · Rare | 32×32 | Guardiano medievale di legno scuro e rovi intrecciati con scudo di foglie smeraldo |
| `elder_stag_boss.png` | Cervo Antico del Bosco | `NATURE` · Boss Piano 10 | 48×48 | Cervo mistico spettrale con grandi corna ramificate cariche di cristalli verdi e muschio splendente |

##### Bioma 3 — Torre delle Rune (Piani 11–15)
| File | Nome in gioco | Scuola / Ruolo | Dim. | Brief Visivo |
|---|---|---|---|---|
| `amber_golem.png` | Golem d'Ambra | `FLAME` · Common | 32×32 | Costrutto medievale di pietra scolpita con nucleo e fessure di ambra incandescente |
| `storm_conjurer.png` | Evocatore di Tempesta | `STORM` · Uncommon | 32×32 | Mago in abito indaco con cappello a punta e sfera di fulmini crepitante tra le mani |
| `shade_knight.png` | Cavaliere d'Ombra | `SHADOW` · Rare | 32×32 | Armatura gotica vuota fluttuante con elmo cornuto e lama viola eterea |
| `astral_archmage_boss.png` | Arcimago dell'Abisso | `SHADOW` · Boss Piano 15 | 48×48 | Sovrano della torre con mantello stellato viola-oro e anello di rune arcane fluttuanti |

#### B. Icone HUD, Scuole & Risorse — 11 Icone (`16×16`, in `app/src/main/assets/icons/`)
| Gruppo | File | Significato / Uso UI |
|---|---|---|
| Scuole (5) | `school_flame.png`, `school_frost.png`, `school_nature.png`, `school_storm.png`, `school_shadow.png` | Badge compatti accanto a nome/HP nemico, alleato e nel Grimorio |
| Azioni Arco (4) | `action_attack.png`, `action_special.png`, `action_seal.png`, `action_party.png` | 4 icone dell'arco di selezione corona in `BattleScreen` (spada/scintilla, stella runica, sigillo/sfera runica, scambio/fiala) |
| Risorse (2) | `icon_rune.png`, `icon_elixir.png` | Contatori Rune di Vincolo ed Elisir in `BattleScreen`, `AltarScreen` e overlay `Squadra / Cura` |

#### C. Icona App Wear OS — 1 Artwork (`512×512`)
| File sorgente | Destinazione | Brief Visivo |
|---|---|---|
| `art/raw/ic_launcher_source.png` | `app/src/main/res/mipmap-*/ic_launcher*.png` | Grimorio / sigillo runico pixel art luminoso su sfondo circolare scuro `#0A0812`, centrato dentro la safe-zone circolare Wear OS |

---

## 7. Architettura Software e Persistenza

### Struttura Package (`com.wearos.arcanedungeon`)
Separazione netta tra logica pura e UI Android/Wear OS:

1. **`domain/`** *(Kotlin puro, zero dipendenze Android → 100% testabile con JUnit su JVM)*:
   - `model/`: `MagicSchool`, `AscensionRank`, `CharacterDef`, `OwnedCharacter`, `ActiveRunState`, `BattleEnemyState`, `SaveState`, `TurnOutcome`.
   - `engine/`:
     - `TypeChart`: tabella efficacia tra le 5 scuole (`1.5f`, `0.7f`, `1.0f`).
     - `DamageCalculator`: calcolo danno deterministico + piccola varianza, critico, moltiplicatore Rango e Legame.
     - `AscensionRules`: calcolo livello da XP, soglie R1/R2/R3, calcolo stat effettive.
     - `CaptureCalculator`: probabilità di vincolo in base a HP% nemico e rarità (con regola Boss `HP <= 30%`).
     - `EncounterGenerator`: estrazione nemici/boss coerente col piano corrente e scaling Abisso Infinito.
     - `TurnResolver`: esegue un turno completo (`BattleAction`) restituendo nuovo `ActiveRunState` + lista eventi animazione/aptica + eventuali modifiche permanenti (`SaveState`).
2. **`data/`** *(Android I/O)*:
   - `CatalogRepository`: carica e valida `assets/catalog.json`.
   - `SpriteRepository`: cache in memoria di `ImageBitmap` caricati sia da `assets/sprites/` (con risoluzione automatica `_r2` / `_r3`) sia da `assets/icons/`, con fallback procedurale anti-crash.
   - `SaveRepository`: `DataStore<Preferences>` con singolo JSON serializzato (`kotlinx.serialization`) e campo `schemaVersion = 1` per future migrazioni sicure.
3. **`ui/`** *(Compose for Wear OS)*:
   - `theme/`: palette OLED (`#000000`, accenti per scuola magica, tipografia leggibile su quadrante tondo).
   - `haptics/`: `WearHapticsController` per tick corona, colpi e sequenza 3-battiti del Sigillo.
   - `components/`: `PixelSprite` (`Canvas` con `FilterQuality.None` + aura di Rango), `RotaryArcMenu` (arco inferiore rotante con `onRotaryScrollEvent` + `FocusRequester`), `HpBar`.
   - `screens/`: `StarterScreen`, `BattleScreen`, `BaseCampScreen`, `TeamScreen`, `GrimoireScreen`, `AltarScreen`.
4. **`tile/`** *(Wear OS Tile opzionale — step finale)*:
   - `DungeonTileService`: mostra sprite del leader, piano massimo raggiunto e bottone rapido `Gioca` che lancia `MainActivity`.

---

## 8. Cosa è Lasciato al Builder (Left to the Builder)

- Versioni esatte di Gradle, Android Gradle Plugin, Kotlin, `kotlinx-serialization` e `androidx.wear.compose` (`1.7.x`) compatibili con `compileSdk = 36` e JDK 21.
- Parametri numerici di bilanciamento (curva XP per livello, costanti danno, soglia pixel-per-detent della corona rotante, probabilità base di cattura), tutti centralizzati in un singolo oggetto `GameBalance` per taratura rapida sul Pixel Watch 4.
- Realizzazione dello script `tools/process_sprites.py` ed esecuzione del pass di generazione in Antigravity per tutti i 33 artwork dell'Art Manifest (con verifica visiva della qualità e della trasparenza).
- Tempi precisi delle micro-animazioni Canvas (lunge, shake, flash, cerchio runico) e durate/ampiezze esatte dei pattern `VibrationEffect`.
- Implementazione del `DungeonTileService` come ultimo step dopo la validazione del core loop sul dispositivo.
