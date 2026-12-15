# KomiTracker

A lightweight, self-hosted Kotlin web application for tracking a Tomokazu Komiya Pokémon card collection.

## Stack

* **Server:** [Ktor](https://ktor.io/) (Netty, JVM 21)
* **Frontend:** Server-side HTML (`kotlinx.html`) + [HTMX](https://htmx.org/) (served statically from `src/main/resources/static/`)
* **Database:** SQLite via [JetBrains Exposed](https://github.com/JetBrains/Exposed) (`exposed-jdbc` + `sqlite-jdbc`), stored locally in `data/komitracker.db`

## Development & Running

| Command | Description |
|---------|-------------|
| `ktor dev` | Run in development mode with continuous compilation and auto-reload |
| `./gradlew run` | Run the server |
| `./gradlew test` | Run tests |
| `./gradlew build` | Build the project |
| `./gradlew buildFatJar` | Build a standalone runnable JAR in `build/libs/` |

By default, the server listens on port `1998` (configured in `src/main/resources/application.yaml`):

```
http://localhost:1998
```
