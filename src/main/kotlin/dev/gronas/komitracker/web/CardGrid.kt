package dev.gronas.komitracker.web

import kotlinx.html.MAIN
import kotlinx.html.classes
import kotlinx.html.div

fun MAIN.cardGrid() {
    div { 
        attributes["hx-get"] = "/cards"
        attributes["hx-trigger"] = "load"
    }
}
