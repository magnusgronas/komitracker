package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.CardTile
import kotlinx.html.FlowContent
import kotlinx.html.br
import kotlinx.html.div
import kotlinx.html.h3
import kotlinx.html.img
import kotlinx.html.p

fun FlowContent.cardTile(card: CardTile) {
    div("pkmn-card") {

        val hasImage = card.imagePath != null
        if (hasImage) {
            img(alt = card.name, src = "images/${card.imagePath}", classes = "card-image") {
                attributes["loading"] = "lazy"
            }
        } else {
            div("card-no-image") { +"No image" }
        }
        h3("card-title") { +card.name }
        div("card-data") { 
            p { +card.setName }
            p { +"${card.localId} • " }
            img(alt = card.rarity, src = fetchRarityIcon(card.rarity), classes = "rarity-icon"){
                attributes["loading"] = "lazy"
            }
        }
    }
}

fun fetchRarityIcon(rarity: String?): String? {
    if (rarity == null) return null
    val path = "images/rarities"
    return when (rarity.lowercase()) {
        "common" -> "$path/common.png"
        "holo rare" -> "$path/rare.png"
        "illustration rare" -> "$path/illustration_rare.png"
        "latios" -> "$path/latios.png"
        "pikachu rare" -> "$path/pikachu_rare.png"
        "promo" -> "$path/promo.png"
        "rare" -> "$path/rare.png"
        "ultra rare" -> "$path/ultra_rare.png"
        "uncommon" -> "$path/uncommon.png"
        "mcdonalds" -> "$path/mcdonalds.png"
        else -> null
    }
}
