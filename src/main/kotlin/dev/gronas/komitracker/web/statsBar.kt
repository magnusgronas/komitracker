package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.CardStats
import kotlinx.html.FlowContent
import kotlinx.html.TagConsumer
import kotlinx.html.div
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.p
import kotlinx.html.span
import kotlinx.html.style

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
}
