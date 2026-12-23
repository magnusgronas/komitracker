package dev.gronas.komitracker.web

import kotlinx.html.BODY
import kotlinx.html.Entities
import kotlinx.html.HEAD
import kotlinx.html.HTML
import kotlinx.html.MAIN
import kotlinx.html.body
import kotlinx.html.classes
import kotlinx.html.div
import kotlinx.html.footer
import kotlinx.html.h1
import kotlinx.html.head
import kotlinx.html.header
import kotlinx.html.id
import kotlinx.html.img
import kotlinx.html.link
import kotlinx.html.main
import kotlinx.html.meta
import kotlinx.html.p
import kotlinx.html.script
import kotlinx.html.span
import kotlinx.html.title
import java.time.Year
import kotlin.time.Clock

fun HTML.pageLayout(
    pageTitle: String = "KomiTracker",
    extraHead: HEAD.() -> Unit = {},
    content: MAIN.() -> Unit,
) {
    head {
        title(pageTitle)
        meta(charset = "utf-8")
        meta(name = "viewport", content = "width=device-width, initial-scale=1")
        meta(name = "theme-color", content = "#cc0000")
        script(src = "/static/htmx.min.js") {}
        link(rel = "stylesheet", href = "/static/style.css")
        link(rel = "icon", href = "/static/favicon.ico")
        link(rel = "icon", type = "image/png", href = "/static/favicon-32x32.png") {
            sizes = "32x32"
        }
        link(rel = "icon", type = "image/png", href = "/static/favicon-16x16.png") {
            sizes = "16x16"
        }
        link(rel = "apple-touch-icon", href = "/static/apple-touch-icon.png") {
            sizes = "180x180"
        }
        link(rel = "manifest", href = "/static/site.webmanifest")
        extraHead()
    }
    body {
        siteHeader()
        main("bg-grid") {
            content()
        }
        siteFooter()
    }
}

fun BODY.siteHeader() {
    header("site-header") {
        div("header-inner") {
            div("pokedex-lights") {
                attributes["aria-hidden"] = "true"
                span("pokedex-lens") {}
                div("pokedex-leds") {
                    span("pokedex-led led-red") {}
                    span("pokedex-led led-yellow") {}
                    span("pokedex-led led-green") {}
                }
            }
            h1("header-logo") {
                img(src = "/static/logo.svg", alt = "KomiTracker") {
                    classes += "main-logo"
                }
            }
            div("header-actions") {

            }
        }
    }
}

fun BODY.siteFooter() {
    val year = Year.now()
    footer {
        p {
            +Entities.copy
            +" $year Magnus Grønås. All rights reserved"
        }
    }
}
