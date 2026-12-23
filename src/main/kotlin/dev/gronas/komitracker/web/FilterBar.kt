package dev.gronas.komitracker.web

import kotlinx.html.FlowContent
import kotlinx.html.InputType
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.option
import kotlinx.html.select
import kotlinx.html.span

fun FlowContent.filterBar() {
    div("floating-bar") {
        // Lives outside <form> so toggling the mobile drawer never triggers HTMX's form change event
        input(type = InputType.checkBox, classes = "filter-toggle-cb") {
            id = "filter-toggle"
        }

        form(classes = "floating-bar-form") {
            attributes["hx-get"] = "/cards"
            attributes["hx-target"] = "#cards"
            attributes["hx-trigger"] = "change, input changed delay:250ms from:input[type=search]"

            label("filter-label filter-search") {
                span { +"Search" }
                input(type = InputType.search, name = "q") { placeholder = "Psyduck..." }
            }

            label("filter-toggle-btn") {
                htmlFor = "filter-toggle"
                +"Filters"
            }

            div("filter-controls") {
                label("filter-label") {
                    span { +"Owned" }
                    select {
                        name = "owned"
                        option { value = "all"; +"All" }
                        option { value = "owned"; +"Owned" }
                        option { value = "missing"; +"Missing" }
                    }
                }
                label("filter-label") {
                    span { +"Language" }
                    select {
                        name = "lang"
                        option { value = ""; +"All" }
                        option { value = "en"; +"En" }
                        option { value = "ja"; +"Jp" }
                    }
                }
                label("filter-label") {
                    span { +"Sort" }
                    select {
                        name = "sort"
                        option { value = "date_desc"; +"Date Desc" }
                        option { value = "date_asc"; +"Date Asc" }
                        option { value = "name"; +"Name" }
                    }
                }
            }
        }
    }
}
