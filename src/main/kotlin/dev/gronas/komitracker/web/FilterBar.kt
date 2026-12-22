package dev.gronas.komitracker.web

import kotlinx.html.FlowContent
import kotlinx.html.InputType
import kotlinx.html.form
import kotlinx.html.input
import kotlinx.html.option
import kotlinx.html.select

fun FlowContent.filterBar() {
    form(classes = "floating-bar") {
        attributes["hx-get"] = "/cards"
        attributes["hx-target"] = "#cards"
        attributes["hx-trigger"] = "change, input changed delay:250ms from:input[type=search]"

        input(type = InputType.search, name = "q") { placeholder = "Search..." }
        select {
            name = "owned"
            option { value = "all"; +"All" }
            option { value = "owned"; +"Owned" }
            option { value = "missing"; +"Missing" }
        }
        select { 
            name = "lang"
            option { value = "en"; +"En" }
            option { value = "ja"; +"Jp" }
        }
        select { 
            name = "sort"
            option { value = "date_desc"; +"Date Desc"}
            option { value = "date_asc"; +"Date Asc"}
            option { value = "name"; +"Name"}
        }
    }
}
