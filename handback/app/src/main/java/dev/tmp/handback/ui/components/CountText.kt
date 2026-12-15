package dev.tmp.handback.ui.components

import java.util.Locale

/**
 * Splits a localized count sentence into the number as that sentence writes it and the remaining words, so the number
 * can be shown large: "4 left" -> ("4", "left"), "تبقى ٤ أغراض" -> ("٤", "تبقى أغراض"), "৪টি বাকি" -> ("৪", "টি বাকি").
 * Plural resources format %d with the configuration locale, so the digits can be Arabic-Indic, Bengali, Devanagari...
 * When the sentence has no number (Arabic "one"/"two" forms), the whole sentence is the rest.
 */
fun splitCount(text: String, n: Int, locale: Locale): Pair<String, String> {
    val localDigits = String.format(locale, "%d", n)
    for (num in listOf(localDigits, n.toString()).distinct()) {
        var from = 0
        while (true) {
            val i = text.indexOf(num, from)
            if (i < 0) break
            val before = i > 0 && Character.isDigit(text[i - 1])
            val after = i + num.length < text.length && Character.isDigit(text[i + num.length])
            if (!before && !after) {
                val rest = text.removeRange(i, i + num.length).replace(Regex("\\s{2,}"), " ").trim()
                return num to rest
            }
            from = i + 1
        }
    }
    return localDigits to text
}
