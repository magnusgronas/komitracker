package dev.gronas.komitracker.web

import kotlinx.html.BODY
import kotlinx.html.Entities
import kotlinx.html.HEAD
import kotlinx.html.HTML
import kotlinx.html.MAIN
import kotlinx.html.body
import kotlinx.html.classes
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
import kotlinx.html.title
import java.time.Year
import kotlin.time.Clock

fun HTML.pageLayout(
    pageTitle: String = "KomiTracker",
    extraHead: HEAD.() -> Unit = {},
    content: MAIN.() -> Unit,
) {
    head {
        meta(charset = "utf-8")
        meta(name = "viewport", content = "width=device-width, initial-scale=1")
        title(pageTitle)
        script(src = "/static/htmx.min.js") {}
        link(rel = "stylesheet", href = "/static/style.css")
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
    header {
        classes += "site-header"
        h1 {
            img(src = "/static/logo.svg", alt = "KomiTracker") {
                classes += "main-logo"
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
