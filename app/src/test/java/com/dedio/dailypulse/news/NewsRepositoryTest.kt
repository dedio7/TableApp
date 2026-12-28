package com.dedio.dailypulse.news

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class NewsRepositoryTest {

    private val repository = NewsRepository()

    @Test
    fun stripHtml_removesTagsCdataAndDecodesEntities() {
        val raw = "<![CDATA[<p>Breaking &amp; <b>News</b>: &quot;Quote&quot; &#039;ok&#039;&nbsp;&lt;tag&gt;</p>]]>"
        val clean = repository.stripHtml(raw).trim()
        assertEquals("Breaking & News: \"Quote\" 'ok' <tag>", clean)
    }

    @Test
    fun stripHtml_collapsesWhitespace() {
        val raw = "  Headline\n\t   with   spaces  "
        assertEquals("Headline with spaces", repository.stripHtml(raw).trim())
    }

    @Test
    fun parseDate_supportsRfc822AndIso8601() {
        val rfcDate = repository.parseDate("Mon, 28 Dec 2026 10:30:00 +0000")
        assertNotNull(rfcDate)

        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = rfcDate!! }
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, cal.get(Calendar.MONTH))
        assertEquals(28, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(10, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, cal.get(Calendar.MINUTE))

        assertNotNull(repository.parseDate("2026-12-28T10:30:00Z"))
        assertNotNull(repository.parseDate("28 Dec 2026 10:30:00 +0100"))
    }

    @Test
    fun parseDate_returnsNullForEmptyOrInvalidStrings() {
        assertNull(repository.parseDate(""))
        assertNull(repository.parseDate("   "))
        assertNull(repository.parseDate("not-a-date"))
    }

    @Test
    fun fetchNews_withEmptySources_returnsEmptyList() = runTest {
        assertTrue(repository.fetchNews(emptyList()).isEmpty())
    }

    @Test
    fun fetchNews_withUnreachableSource_failsGracefullyWithEmptyList() = runTest {
        val unreachable = listOf(RssSource("Offline", "https://127.0.0.1:1/feed.xml", "EN"))
        val result = repository.fetchNews(unreachable)
        assertTrue(result.isEmpty())
    }

    @Test
    fun defaultRssSources_allUseHttps() {
        val httpSources = DEFAULT_RSS_SOURCES.filter { !it.url.startsWith("https://", ignoreCase = true) }
        assertTrue("Expected no non-HTTPS default RSS sources, found: $httpSources", httpSources.isEmpty())
    }
}
