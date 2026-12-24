package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.CardDetail
import kotlinx.html.FlowContent
import kotlinx.html.TagConsumer
import kotlinx.html.dialog

fun FlowContent.cardModal(card: CardDetail) {
    cardModal(card)
}

fun TagConsumer<*>.cardModal(card: CardDetail) {
    dialog {  }
}
