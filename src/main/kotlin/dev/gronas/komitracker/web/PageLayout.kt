package dev.gronas.komitracker.web

import kotlinx.html.*
import java.time.Year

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
        script(src = "/static/modal.js") { defer = true }

        link(rel = "stylesheet", href = "/static/css/base.css")
        link(rel = "stylesheet", href = "/static/css/layout.css")
        link(rel = "stylesheet", href = "/static/css/cards.css")
        link(rel = "stylesheet", href = "/static/css/stats.css")
        link(rel = "stylesheet", href = "/static/css/filters.css")
        link(rel = "stylesheet", href = "/static/css/modal.css")
        link(rel = "icon", href = "/static/favicon.ico")
        link(rel = "icon", type = "image/png", href = "/static/favicon-32x32.png") { sizes = "32x32" }
        link(rel = "icon", type = "image/png", href = "/static/favicon-16x16.png") { sizes = "16x16" }
        link(rel = "apple-touch-icon", href = "/static/apple-touch-icon.png") { sizes = "180x180" }
        link(rel = "manifest", href = "/static/site.webmanifest")
        extraHead()
    }
    body {
        siteHeader()
        main("bg-grid") {
            content()
        }
        siteFooter()
        dialog { id = "card-modal" }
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
    footer("site-footer") {
        p {
            +Entities.copy
            +" $year Magnus Grønås. All rights reserved"
        }
    }
}
