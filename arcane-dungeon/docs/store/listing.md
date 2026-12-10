# Arcane Dungeon — Scheda Google Play Store (Wear OS)

Pacchetto di rilascio e testi pronti per il copia-incolla su Google Play Console per **`xyz.dariocast.arcanedungeon`**.

---

## 1. Asset grafici pronti in questa cartella

| Asset Play Console | File locale | Specifiche verificate |
|---|---|---|
| **Icona app** | [`icon-512.png`](icon-512.png) | `512×512` px PNG RGB |
| **Immagine in primo piano (Feature Graphic)** | [`feature-graphic-1024x500.png`](feature-graphic-1024x500.png) | `1024×500` px PNG RGB |
| **Screenshot Wear OS 1 (Battaglia P18)** | [`screenshots/01-battle.png`](screenshots/01-battle.png) | `480×480` px PNG RGB (`1:1`, senza cornice) |
| **Screenshot Wear OS 2 (Squadra & Elisir)** | [`screenshots/02-party-overlay.png`](screenshots/02-party-overlay.png) | `480×480` px PNG RGB (`1:1`, senza cornice) |
| **Screenshot Wear OS 3 (Scelta Starter)** | [`screenshots/03-starter.png`](screenshots/03-starter.png) | `480×480` px PNG RGB (`1:1`, senza cornice) |
| **Screenshot Wear OS 4 (Campo Base)** | [`screenshots/04-base-camp.png`](screenshots/04-base-camp.png) | `480×480` px PNG RGB (`1:1`, senza cornice) |
| **Screenshot Wear OS 5 (Grimorio)** | [`screenshots/05-grimoire.png`](screenshots/05-grimoire.png) | `480×480` px PNG RGB (`1:1`, senza cornice) |
| **Screenshot Wear OS 6 (Guida Rapida `?`)** | [`screenshots/06-guide.png`](screenshots/06-guide.png) | `480×480` px PNG RGB (`1:1`, senza cornice) |

*(Rigenerazione icona e feature graphic: `uv run --python 3.12 --with pillow python arcane-dungeon/tools/generate_store_assets.py`)*

---

## 2. Scheda dello Store — Italiano (`it-IT`)

### Titolo app (14 / 30 caratteri)
```text
Arcane Dungeon
```

### Breve descrizione (78 / 80 caratteri)
```text
RPG tattico pixel art per Wear OS: duelli rapidi a turni e creature da legare.
```

### Descrizione completa
```text
Scendi nei sotterranei di Arcane Dungeon direttamente dal tuo polso! Un RPG tattico a turni e collezionismo di creature in pixel art, progettato nativamente per schermi OLED circolari Wear OS e pensato per partite rapide nei tempi morti.

• Pensato per il polso (100% Standalone & Offline)
Gioca un turno o un intero piano senza smartphone né connessione di rete. Ogni azione si salva automaticamente sul dispositivo: abbassa il polso quando vuoi e riprendi dallo stesso istante.

• Controlli a una mano con Corona & Tocco
Ruota la corona del tuo smartwatch (con feedback aptico dedicato) o tocca l'anello inferiore per scegliere l'azione, poi tocca il centro per confermare.

• 5 Scuole Magiche & Strategia Tattica
Sfrutta la ruota elementale (Fiamma > Natura > Tempesta > Gelo > Fiamma con ×1.5 efficace / ×0.7 resistente, più Ombra su Ombra) guidato dagli indicatori live ▲x1.5 e ▼x0.7 e dai telegrafi ! sulle mosse speciali nemiche.

• 15 Creature & Eroi da Collezionare
Scegli il tuo Apprendista iniziale e lega nuove creature usando le Rune di Sigillo. Fai salire di livello la squadra fino al Lv. 50, raggiungi i ranghi di Novizio, Adepto (Lv. 10) e Arcimago (Lv. 25), e infondi l'Essenza dei duplicati per aumentare permanentemente il Legame.

• Biomi, Altari & Abisso Infinito
Affronta 3 biomi da 5 piani con Boss ai piani 5, 10 e 15, sblocca i checkpoint permanenti al Campo Base, potenzia l'equipaggiamento agli Altari Arcani e spingiti oltre nell'Abisso Infinito (Piano 16+).

• Zero pubblicità, zero tracciamento
Nessun annuncio, nessun acquisto in-app, nessuna raccolta dati. Include anche il Tile rapido per lanciare subito la tua run dal carosello dell'orologio.
```

---

## 3. Store Listing — English (`en-US`)

### App title (14 / 30 chars)
```text
Arcane Dungeon
```

### Short description (78 / 80 chars)
```text
Tactical pixel RPG for Wear OS: quick turn-based battles & collectible heroes.
```

### Full description
```text
Descend into Arcane Dungeon straight from your wrist! A pixel-art turn-based tactical RPG and creature collector natively built for circular Wear OS OLED displays and quick bite-sized sessions.

• Built for your wrist (100% Standalone & Offline)
Play two turns or clear a full floor without a phone or internet connection. Every single turn saves automatically on your watch — drop your wrist anytime and resume right where you left off.

• One-handed Crown & Tap Controls
Twist your watch's rotating crown (with tactile haptic feedback) or tap the lower arc ring to pick your move, then tap the center bar to confirm.

• 5 Magic Schools & Tactical Matchups
Master the elemental wheel (Flame > Nature > Storm > Frost > Flame for ×1.5 effective / ×0.7 resisted, plus Shadow vs Shadow) with live ▲x1.5 / ▼x0.7 indicators and ! enemy special telegraphs.

• 15 Collectible Heroes & Creatures
Pick your starting Apprentice and bind defeated foes using Seal Runes. Level your squad up to Lv. 50, unlock Novice, Adept (Lv. 10), and Archmage (Lv. 25) ascensions, and infuse duplicate Essence to permanently boost Bond stats.

• Biomes, Altars & Infinite Abyss
Conquer 3 five-floor biomes with Boss battles at Floors 5, 10, and 15, unlock permanent Base Camp checkpoints, spend Runes at Arcane Altars, and push deeper into the Endless Abyss (Floor 16+).

• Zero ads, zero tracking
No ads, no in-app purchases, and zero data collection. Includes a Wear OS Tile for one-tap resume directly from your watch carousel.
```

---

## 4. Configurazione Play Console & GitHub Pages

### A. Attivare Privacy Policy su GitHub Pages
Il file bilingue pronto per GitHub Pages si trova in [`docs/privacy.html`](../../../docs/privacy.html) (con pagina indice [`docs/index.html`](../../../docs/index.html)) nella root del repository `wearos-microgames`:
1. Fai push del branch `main` su GitHub (`github.com/<tuo-utente>/wearos-microgames`).
2. Su GitHub apri **Settings → Pages → Build and deployment**:
   - **Source**: `Deploy from a branch`
   - **Branch**: `main` · **Folder**: `/docs`
3. L'URL pubblico da incollare in Play Console (*Norme sulla privacy*) sarà:
   ```text
   https://<tuo-utente>.github.io/wearos-microgames/privacy.html
   ```

### B. Fattore di forma Wear OS (obbligatorio prima dell'upload)
In Google Play Console:
1. **Test e rilascio → Impostazioni avanzate → Fattori di forma → Aggiungi fattore di forma → Wear OS**.
2. Accetta i termini di distribuzione Wear OS.
3. Carica gli screenshot [`screenshots/*.png`](screenshots/) nella scheda dedicata **Wear OS** della *Scheda dello Store principale*.

### C. Contenuti dell'app & Sicurezza dei dati
- **Categoria**: Gioco → Gioco di ruolo (RPG)
- **Pubblicità**: No (l'app non contiene annunci)
- **Accesso alle app**: Tutte le funzionalità sono disponibili senza accesso speciale / login
- **Sicurezza dei dati (Data Safety)**:
  - *L'app raccoglie o condivide dati degli utenti obbligatori?* → **No**
  - *Tutti i salvataggi restano esclusivamente in locale sul dispositivo (`DataStore`).*
- **Pubblico target**: Consigliato **13+** (o **16+ / 18+**) per evitare i requisiti extra del programma Famiglie
- **Classificazione contenuti (IARC)**: Fantasy lieve in pixel art a turni, nessuna violenza grafica, nessuna chat online, nessun acquisto → previsto **PEGI 3 / PEGI 7**
