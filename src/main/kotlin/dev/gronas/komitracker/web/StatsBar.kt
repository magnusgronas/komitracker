package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.CardStats
import kotlinx.html.*

fun FlowContent.statsBar(stats: CardStats) {
    consumer.statsBar(stats)
}

fun TagConsumer<*>.statsBar(stats: CardStats) {
    val hpTier = when {
        stats.ownedPercent >= 50.0 -> "hp-high"
        stats.ownedPercent >= 20.0 -> "hp-mid"
        else -> "hp-low"
    }

    div("stats-top") {
        div("stats-wrapper") {
            div("hp-header") {
                span("hp-name") { +"TOMOKAZU KOMIYA" }
                span("hp-level") { +"${"%.1f".format(java.util.Locale.US, stats.ownedPercent)}%" }
            }

            div("hp-capsule") {
                span("hp-label") { +"HP" }
                div("progress-track") {
                    attributes["role"] = "progressbar"
                    attributes["aria-valuenow"] = stats.ownedCount.toString()
                    attributes["aria-valuemax"] = stats.totalCount.toString()

                    div("progress-fill $hpTier") {
                        style = "width: ${"%.1f".format(java.util.Locale.US, stats.ownedPercent)}%"
                    }
                }
            }

            div("hp-numbers") {
                +"${stats.ownedCount} / ${stats.totalCount}"
            }
        }

        div("money-box") {
            div("money-row") {
                span("money-label") { +"SPENT" }
                span("money-value") { +"${formatNok(stats.moneySpentNok)} kr" }
            }
            div("money-row money-placeholder") {
                span("money-label") { +"VALUE" }
                span("money-value") { +"Placeholder (for now) kr" }
            }
        }
    }

    div("era-stats") {
        for ((era, owned, total) in stats.byEra) {
            val complete = if (total > 0 && owned == total) " complete" else ""
            span("era-pill$complete") {
                title = era
                img(alt = era, src = fetchEraIcon(era), classes = "era-icon")
                span("era-pill-count") { +"$owned/$total" }
            }
        }
    }
}

private fun formatNok(amount: Int): String =
    amount.toString().reversed().chunked(3).joinToString(" ").reversed()

private fun fetchEraIcon(era: String): String = when (era.lowercase()) {
    "neo" -> "/static/eras/neo.png"
    "e-card" -> "/static/eras/ecard.png"
    "ex" -> "/static/eras/ex.png"
    "dp/pl" -> "/static/eras/dp_pl.png"
    "hgss" -> "/static/eras/hgss.png"
    "bw" -> "/static/eras/bw.png"
    "xy" -> "/static/eras/xy.png"
    "sm" -> "/static/eras/sm.png"
    "swsh" -> "/static/eras/swsh.png"
    "sv" -> "/static/eras/sv.png"
    "mega" -> "/static/eras/mega.png"
    "promos" -> "/static/rarities/promo.png"
    "jp only" -> "/static/eras/jp_only.svg"
    else -> "/static/rarities/promo.png"
}
