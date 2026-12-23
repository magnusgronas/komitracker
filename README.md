# KomiTracker

A lightweight, self-hosted Kotlin web application for tracking a **Tomokazu Komiya** Pokémon TCG card collection, styled after classic Pokémon FireRed / Pokédex UI.

## Features

* **Visual Card Binder Grid:** Responsive card grid where unowned cards are greyed out and owned cards light up in full color, toggled live via HTMX without page reloads.
* **Live Collection Stats:** Pokémon FireRed-inspired HP progress bar (`owned / total` + percentage) and per-rarity progress pills that update automatically via `HX-Trigger` whenever a card is toggled.
* **Search, Filter & Sort:** Sticky bottom control bar supporting live search by card name, set, or collector number, owned/missing filter, language filter, and sorting by release date or name.
* **TCGdex Sync & Japanese Exclusives:** Concurrently downloads high-resolution WebP scans and metadata (set names, official set totals, release dates, rarities) from TCGdex while filtering out TCG Pocket cards, plus a curated seed file (`jp-exclusives.json`) for Japanese-only releases (Vending Series 1–3, Pokémon VS, promos).
* **PWA:** Includes favicons and `site.webmanifest` for *Add to Home Screen* mobile use.

## Stack

* **Server:** [Ktor](https://ktor.io/) (Netty, JVM 21)
* **Frontend:** Server-side HTML (`kotlinx.html`) + [HTMX](https://htmx.org/) + plain CSS
* **Database:** SQLite via [JetBrains Exposed](https://github.com/JetBrains/Exposed) (`exposed-jdbc` + `sqlite-jdbc`), stored locally in `data/komitracker.db`
* **Card Data:** [TCGdex API v2](https://tcgdex.dev/) (via Java 21 `HttpClient` + `kotlinx.serialization`)

Runtime data (ignored by Git) lives in `data/`:
* `data/komitracker.db` — SQLite database (WAL mode)
* `data/images/en/` — Downloaded English card scans (`.webp`)
* `data/images/ja/` — Japanese card scans (`.webp`)

## Getting Started

1. **Sync cards & download images:**
   ```bash
   ./gradlew syncCards
   ./gradlew seedJpExclusives
   ```
2. **Start the dev server** (auto-reloads on changes):
   ```bash
   ktor dev
   ```
3. Open `http://localhost:1998`.

## Commands

| Command | Description |
|---------|-------------|
| `./gradlew syncCards` | Fetch Komiya cards, set metadata, rarities, and `.webp` scans from TCGdex |
| `./gradlew seedJpExclusives` | Seed Japanese-exclusive cards from `src/main/resources/jp-exclusives.json` |
| `ktor dev` | Run in development mode with continuous compilation and auto-reload |
| `./gradlew run` | Run the server |
| `./gradlew test` | Run tests |
| `./gradlew buildFatJar` | Build a standalone runnable JAR in `build/libs/` |

## Self-Hosting (Tailscale)

Designed to run privately on a single-user homelab without authentication by binding to localhost and exposing via Tailscale:

```bash
./gradlew buildFatJar
java -Xmx128m -jar build/libs/komitracker-all.jar
tailscale serve --bg http://127.0.0.1:1998
```

## TODO

- [ ] **Edit card data:** Edit metadata, condition (`NM` / `LP` / `MP` / `Graded`), variant (`Normal` / `Reverse Holo` / `1st Ed`), and personal notes.
    - [ ] **Card detail modal:** Click a card to view a larger high-res scan alongside full metadata, condition, pricing, and notes.
- [ ] **Manual card upload:** Add custom cards (e.g. Japanese/Chinese releases and promos not on TCGdex) with image upload.
- [ ] **Wishlist / "Hunting" flag:** Mark priority missing cards for quick reference on mobile.
- [ ] **Pricing & value statistics:** Track market value, price paid, total collection value, and remaining cost to complete the set.
- [ ] **Language switcher per card (`EN` / `JP` / `ZH`):** Attach alternate-language printings to an existing artwork and switch between them.
- [ ] **Clickable rarity pills & `JP Only` filter:** Filter the card grid directly from the rarity pills and add a Japanese-exclusive filter.
- [ ] **Binder View (3×3):** Paginated layout matching physical binder pages. For sorting cards in a physical binder
- [ ] **In-app Sync button (`POST /sync`):** Trigger TCGdex sync directly from the Pokédex header.
- [ ] **One-click Backup / Export:** Export collection data as JSON/CSV or download a `komitracker.db` backup snapshot.
