package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.CardTile
import kotlinx.html.*
import java.io.File

fun FlowContent.cardTile(card: CardTile, oob: Boolean = false) {
    consumer.cardTile(card, oob)
}

fun TagConsumer<*>.cardTile(card: CardTile, oob: Boolean = false) {
    div("pkmn-card") {
        id = "card-${card.cardId}"
        if (oob) attributes["hx-swap-oob"] = "true"
        val hasImage = card.imagePath != null
        div("card-image-wrapper") {

            // Clicking image opens modal
            attributes["hx-get"] = "/cards/${card.cardId}"
            attributes["hx-target"] = "#card-modal"
            attributes["hx-swap"] = "innerHTML"

            if (hasImage) {
                img(alt = card.name, src = "/images/${thumbPath(card.imagePath)}", classes = "card-image") {
                    attributes["loading"] = "lazy"
                    attributes["decoding"] = "async"
                }
            } else {
                div("card-no-image") { +"No image" }
            }
            if (card.jpOnly) {
                span("badge badge-jp") {
                    title = "Japanese Exclusive"
                    img(src = "/static/eras/jp_only.svg", alt = "", classes = "badge-flag")
                    +"EXCL."
                }
            }
            // span("badge badge-price") { +"$12" }
        }
        h3("card-title") { +card.name }
        div("card-data") {
            span { +card.setName }
            div("card-number-row") {
                span("number") { +card.localId }
                if (card.rarity != "None" && card.rarity != null) {
                    span { +" • " }
                    img(alt = card.rarity, src = fetchRarityIcon(card.rarity), classes = "rarity-icon") {
                        attributes["loading"] = "lazy"
                    }
                    span { +rarityLabel(card.rarity) }
                }
            }
        }
        toggleOwnedButton(card)
    }
}

fun FlowContent.toggleOwnedButton(card: CardTile) = consumer.toggleOwnedButton(card)

fun TagConsumer<*>.toggleOwnedButton(card: CardTile) {
    val state = if (card.owned) "owned" else "not-owned"
    button(classes = "toggle-owned-btn $state") {
        attributes["hx-post"] = "/cards/${card.cardId}/toggle-owned"
        attributes["hx-swap"] = "outerHTML"
        +(if (card.owned) "Owned" else "Not owned")
    }
}

fun rarityLabel(rarity: String): String = when (rarity.lowercase()) {
    "latios", "mcdonalds" -> "Promo"
    else -> rarity
}

fun fetchRarityIcon(rarity: String): String {
    val path = "/static/rarities"
    val file = when (rarity.lowercase()) {
        "common" -> "common.png"
        "holo rare" -> "rare.png"
        "illustration rare" -> "illustration_rare.png"
        "latios" -> "latios.png"
        "pikachu rare" -> "pikachu_rare.png"
        "promo" -> "promo.png"
        "rare" -> "rare.png"
        "ultra rare" -> "ultra_rare.png"
        "uncommon" -> "uncommon.png"
        "mcdonalds" -> "mcdonalds.png"
        else -> "common.png"
    }
    return "/static/rarities/$file"
}

private fun thumbPath(imagePath: String): String {
    val dir = imagePath.substringBeforeLast("/")
    val file = imagePath.substringAfterLast("/")
    val thumb = "$dir/thumbs/$file"
    return if (File("data/images/$thumb").exists()) thumb else imagePath
}
