package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.CardCondition
import dev.gronas.komitracker.db.CardDetail
import dev.gronas.komitracker.db.OwnedCopy
import kotlinx.html.*
import java.time.LocalDate

fun FlowContent.cardModal(card: CardDetail) {
    consumer.cardModal(card)
}

fun TagConsumer<*>.cardModal(card: CardDetail) {
    div("pokedex-modal") {
        div("pm-topbar") {
            div("pm-tile-tab") {
                span("pm-title") { +"CARD INFO" }
            }
            div("pm-nav-bar") {
                button(type = ButtonType.button, classes = "pm-close-button") {
                    attributes["onclick"] = "this.closest('dialog')?.close()"
                    +"CLOSE"
                }
            }
        }
        div("pm-body") {
            div("pm-card-panel") {
                div("pm-card-header") {
                    card.dexId?.let { span("pm-dex") { +"#${it.toString().padStart(3, '0')}" } }
                    span("pm-name") { +card.tile.name }
                    span("pm-pokeball ${if (card.tile.owned) "owned" else ""}") {
                        title = if (card.tile.owned) "Owned" else "Not owned"

                    }
                }
                div("pm-image-frame") {
                    if (card.tile.imagePath != null) {
                        img(src = "/images/${card.tile.imagePath}", alt = card.tile.name, classes = "pm-card-image")
                    } else {
                        div("card-no-image") { +"No image" }
                    }
                }
            }
            div("pm-info-panel") {
                pmRow("No") { +card.tile.localId }
                pmRow("SET") { +card.tile.setName }
                if (card.types.isNotEmpty()) {
                    pmRow("Type") {
                        // NOTE: future proofing ig, def wont have a dual type card in the future, but maybe the application will be expanded
                        div("pm-types") {
                            for (t in card.types) {
                                span("pm-type type-${t.lowercase()}") { +t.uppercase() }
                            }
                        }
                    }
                }
                card.hp?.let { pmRow("HP") { +"$it" } }
                card.stage?.let { stage ->
                    pmRow("STAGE") {
                        +if (card.evolveFrom != null) "$stage (from ${card.evolveFrom})" else stage
                    }
                }
                card.trainerType?.let { pmRow("CLASS") { +"Trainer • $it" } }
                card.energyType?.let { pmRow("CLASS") { +"Energy • $it" } }
                card.tile.rarity?.takeIf { it != "None" }?.let { rarity ->
                    pmRow("RARITY") {
                        img(src = fetchRarityIcon(rarity), alt = rarity, classes = "rarity-icon")
                        +rarity
                    }
                }
                card.tile.releaseDate?.let { pmRow("DATE") { +it } }

            }
        }
        div("pm-memo-wrap") {
            div("pm-memo-box") { +"TRAINER MEMO" }
            div("pm-memo-box") {
                card.description?.let { desc ->
                    p("pm-flavor") { +desc }
                }
                if (card.copies.isEmpty()) {
                    p("pm-empty-note") { +"Not in collection yet" }
                    copyForm(card, null)
                } else {
                    for (copy in card.copies) {
                        details("copy-accordion") {
                            open = card.copies.size == 1
                            summary("copy-summary") { 
                                +"${copy.lang.uppercase()} • ${variantLabel(copy.variant)} • ${copy.condition?.name ?: "NM"} • ${copy.quantity}"
                                copy.pricePaidNok?.let { +" • $it NOK" }
                            }
                            copyForm(card, copy)
                        }
                    }
                    details("copy-accordion add-copy") { 
                        summary("copy-summary") { +"+ Add another copy" }
                        copyForm(card, null)
                    }
                }
            }
        }
    }
}

private fun FlowContent.pmRow(label: String, value: FlowContent.() -> Unit) {
    div("pm-row") {
        span("pm-label") { +label }
        div("pm-value") { value() }
    }
}
