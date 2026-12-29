package dev.gronas.komitracker.web

import dev.gronas.komitracker.db.CardCondition
import kotlinx.html.*

fun FlowContent.filterBar(languages: List<String>) {
    div("floating-bar") {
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
                    div("select-wrap") {
                        select {
                            name = "owned"
                            option { value = "all"; +"All" }
                            option { value = "owned"; +"Owned" }
                            option { value = "missing"; +"Missing" }
                        }
                    }
                }
                label("filter-label") {
                    span { +"Language" }
                    div("select-wrap") {
                        select {
                            name = "lang"
                            option { value = ""; +"All" }
                            for (lang in languages) {
                                option { value = lang; +langLabel(lang) }
                            }
                        }
                    }
                }
                label("filter-label") { 
                    span { +"Condition" }
                    div("select-wrap") { 
                        select { 
                            name = "condition"
                            option { value = ""; +"All" }
                            for (cond in CardCondition.entries) {
                                option { value = cond.name; +cond.name }
                            }
                        }
                    }
                }
                label("filter-label") {
                    span { +"Sort" }
                    div("select-wrap") {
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
}

private fun langLabel(code: String) = when (code) {
    "en" -> "En"
    "ja" -> "Ja"
    "zh" -> "Ch"
    else -> code.replaceFirstChar { it.uppercase() }
}
