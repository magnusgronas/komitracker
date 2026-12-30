package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.CardCondition
import dev.gronas.komitracker.db.CardDetail
import dev.gronas.komitracker.db.OwnedCopy
import kotlinx.html.*
import java.time.LocalDate

private val COMMON_LANGS = listOf(
    "en" to "English",
    "ja" to "Japanese",
    "zh" to "Chinese",
)

private val OTHER_LANGS = listOf(
    "ko" to "Korean",
    "de" to "German",
    "fr" to "French",
    "es" to "Spanish",
    "it" to "Italian",
    "pt" to "Portuguese",
)

fun variantLabel(variant: String): String = when (variant.lowercase()) {
    "normal" -> "Normal"
    "holo" -> "Holo"
    "reverse" -> "Reverse"
    "first_edition" -> "1st Edition"
    "w_promo" -> "W Promo"
    else -> variant.replace("_", " ").replaceFirstChar { it.uppercase() }
}

fun FlowContent.copyForm(card: CardDetail, copy: OwnedCopy? = null) {
    val owned = copy != null
    val postUrl = if (owned) "/cards/${card.tile.cardId}/copies/${copy.id}" else "/cards/${card.tile.cardId}/copies"
    val currentCond = copy?.condition ?: CardCondition.NM
    val variants =
        (card.availableVariants.ifEmpty { listOf("normal", "holo") } + listOfNotNull(copy?.variant)).distinct()
    val currentVar = copy?.variant ?: variants.first()
    val currentDate = LocalDate.now().toString()
    val currentLang = copy?.lang ?: card.tile.lang

    form(classes = "copy-form") {
        attributes["hx-post"] = postUrl
        attributes["hx-target"] = "closest .pokedex-modal"
        attributes["hx-swap"] = "outerHTML"

        label {
            span { +"Condition" }
            select {
                name = "condition"
                for (cond in CardCondition.entries) {
                    option {
                        value = cond.name
                        selected = cond == currentCond
                        +cond.label
                    }
                }
            }
        }
        label {
            span { +"Language" }
            select {
                name = "lang"
                optGroup("Common") {
                    for ((code, label) in COMMON_LANGS) {
                        option {
                            value = code
                            selected = code.equals(currentLang, ignoreCase = true)
                            +label
                        }
                    }
                }
                optGroup("Other") {
                    for ((code, label) in OTHER_LANGS) {
                        option {
                            value = code
                            selected = code.equals(currentLang, ignoreCase = true)
                            +label
                        }
                    }
                }
            }
        }
        label {
            span { +"Variant" }
            select {
                name = "variant"
                for (v in variants) {
                    option {
                        value = v
                        selected = v == currentVar
                        +variantLabel(v)
                    }
                }
            }
        }
        label {
            span { +"Quantity" }
            input(type = InputType.number) {
                name = "quantity"
                min = if (owned) "0" else "1"
                value = copy?.quantity?.toString() ?: "1"
            }
        }
        label {
            span { +"Price paid" }
            div("currency-input") {
                input(type = InputType.number) {
                    name = "price_paid_nok"
                    min = "0"
                    step = "1"
                    attributes["inputmode"] = "numeric"
                    placeholder = "0"
                    value = copy?.pricePaidNok?.toString() ?: ""
                }
                span { +"NOK" }
            }
        }
        label {
            span { +"Date acquired" }
            div("date-input") {
                input(type = InputType.date) {
                    name = "date_acquired"
                    value = if (owned) copy.acquiredDate ?: "" else currentDate
                }
                button(type = ButtonType.button, classes = "date-clear-btn") {
                    title = "Clear date"
                    attributes["onclick"] = "this.previousElementSibling.value = ''"
                    +"×"
                }
            }
        }
        label("copy-field-full") {
            span { +"Notes" }
            input(type = InputType.text) {
                name = "notes"
                placeholder = "Where you got it, flaws, etc..."
                value = copy?.notes ?: ""
            }
        }
        div("copy-actions") {
            button(type = ButtonType.submit, classes = "btn-save") {
                +(if (owned) "Update" else "Add to Collection")
            }
            if (owned) {
                button(type = ButtonType.button, classes = "btn-delete") {
                    attributes["hx-post"] = "/cards/${card.tile.cardId}/copies/${copy.id}/delete"
                    attributes["hx-target"] = "closest .pokedex-modal"
                    attributes["hx-swap"] = "outerHTML"
                    attributes["hx-confirm"] = "Delete this copy?"
                    +"Delete"
                }
            }
        }
    }
}
