package dev.tmp.handback

import dev.tmp.handback.ui.components.splitCount
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/** The big "N left" number must use the sentence's own digits and must not repeat inside the rest of the sentence. */
class CountTextTest {
    private fun f(locale: Locale, pattern: String, n: Int) = String.format(locale, pattern, n)

    @Test fun latin() {
        assertEquals("4" to "left", splitCount("4 left", 4, Locale.US))
        assertEquals("4" to "Noch übrig", splitCount("Noch 4 übrig", 4, Locale.GERMANY))
    }

    @Test fun localDigitsAreRemovedNotDuplicated() {
        for ((tag, pattern) in listOf("ar" to "تبقى %d أغراض", "fa" to "%d مورد مانده", "bn" to "%dটি বাকি", "mr" to "%d शिल्लक", "my" to "%d ခု ကျန်")) {
            val loc = Locale.forLanguageTag(tag)
            val text = f(loc, pattern, 4)
            val (num, rest) = splitCount(text, 4, loc)
            assertEquals("$tag: number as written", f(loc, "%d", 4), num)
            assertEquals("$tag: rest has no digits left: $rest", false, rest.any { Character.isDigit(it) })
        }
    }

    @Test fun wordBoundaries() {
        assertEquals("1" to "of 12 back", splitCount("1 of 12 back", 1, Locale.US))
        assertEquals("12" to "left", splitCount("12 left", 12, Locale.US))
    }

    @Test fun sentenceWithoutNumberIsKeptWhole() {
        val ar = Locale.forLanguageTag("ar")
        assertEquals("تبقّى غرض واحد", splitCount("تبقّى غرض واحد", 1, ar).second)
    }
}
