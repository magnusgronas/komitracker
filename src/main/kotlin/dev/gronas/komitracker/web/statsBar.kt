package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.CardStats
import kotlinx.html.FlowContent
import kotlinx.html.TagConsumer
import kotlinx.html.div
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.id
import kotlinx.html.img
import kotlinx.html.p
import kotlinx.html.span
import kotlinx.html.style
import kotlinx.html.title

fun FlowContent.statsBar(stats: CardStats) {
    consumer.statsBar(stats)
}

fun TagConsumer<*>.statsBar(stats: CardStats) {
    val hpTier = when {
        stats.ownedPercent >= 50.0 -> "hp-high"
        stats.ownedPercent >= 20.0 -> "hp-mid"
        else -> "hp-low"
    }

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

    div("rarity-stats") {
        for ((rarity, owned, total) in stats.byRarity) {
            span(if (owned == total) "rarity-pill complete" else "rarity-pill") {
                title = rarity
                img(alt = rarity, src = fetchRarityIcon(rarity), classes = "rarity-icon")
                +"$owned/$total"
            }
        }
    }
}
