package com.beekay.thoughts.util

import android.util.Patterns
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration

/** Turns web URLs (and optionally phone numbers) in [text] into clickable links. */
fun linkify(text: String, linkColor: Color, phones: Boolean = false): AnnotatedString =
    buildAnnotatedString {
        append(text)
        val styles = TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
        val taken = mutableListOf<IntRange>()
        fun free(s: Int, e: Int) = taken.none { s < it.last + 1 && e > it.first }

        val web = Patterns.WEB_URL.matcher(text)
        while (web.find()) {
            val raw = web.group()
            val url = if (raw.contains("://")) raw else "https://$raw"
            addLink(LinkAnnotation.Url(url, styles), web.start(), web.end())
            taken += web.start() until web.end()
        }
        if (phones) {
            val phone = Patterns.PHONE.matcher(text)
            while (phone.find()) {
                val digits = phone.group().count { it.isDigit() }
                if (digits >= 7 && free(phone.start(), phone.end())) {
                    val number = phone.group().filter { it.isDigit() || it == '+' }
                    addLink(LinkAnnotation.Url("tel:$number", styles), phone.start(), phone.end())
                }
            }
        }
    }

