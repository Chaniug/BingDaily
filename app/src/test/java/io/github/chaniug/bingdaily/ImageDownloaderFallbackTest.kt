package io.github.chaniug.bingdaily

import io.github.chaniug.bingdaily.data.BingRepository
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class ImageDownloaderFallbackTest {
    private lateinit var server: MockWebServer
    private lateinit var repo: BingRepository

    private val portraitBytes = byteArrayOf(1, 2, 3, 4)
    private val uhdBytes = byteArrayOf(9, 8, 7, 6, 5, 4)

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val host = server.url("/").toString().trimEnd('/')
        repo = BingRepository(client = OkHttpClient(), host = host)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun nativePortraitSucceedsOnFirstTry() {
        server.enqueue(MockResponse().setResponseCode(200).setBody(okio.Buffer().write(portraitBytes)))

        val result = kotlinx.coroutines.runBlocking { repo.download("/th?id=OHR.PortraitTest") }

        assertArrayEquals(portraitBytes, result.bytes)
        assertFalse(result.usedFallback)
        assertEquals(1, server.requestCount)
        assertEquals("OHR.PortraitTest_1080x1920.jpg", server.takeRequest().requestUrl?.queryParameter("id"))
    }

    @Test
    fun missingPortraitFallsBackToUhd() {
        server.enqueue(MockResponse().setResponseCode(404))
        server.enqueue(MockResponse().setResponseCode(200).setBody(okio.Buffer().write(uhdBytes)))

        val result = kotlinx.coroutines.runBlocking { repo.download("/th?id=OHR.FallbackTest") }

        assertArrayEquals(uhdBytes, result.bytes)
        assertTrue(result.usedFallback)
        assertEquals(2, server.requestCount)
        assertEquals("OHR.FallbackTest_1080x1920.jpg", server.takeRequest().requestUrl?.queryParameter("id"))
        assertEquals("OHR.FallbackTest_UHD.jpg", server.takeRequest().requestUrl?.queryParameter("id"))
    }

    @Test(expected = IOException::class)
    fun throwsWhenBothSourcesFail() {
        server.enqueue(MockResponse().setResponseCode(500))
        server.enqueue(MockResponse().setResponseCode(503))
        kotlinx.coroutines.runBlocking { repo.download("/th?id=OHR.Broken") }
    }

    @Test
    fun fetchRecentMergesTwoPagesWithoutDuplicates() {
        val page1 = """{"images":[{"startdate":"20261226","urlbase":"/th?id=OHR.Day1","title":"T1"}]}"""
        val page2 = """{"images":[{"startdate":"20261226","urlbase":"/th?id=OHR.Day1","title":"T1"},{"startdate":"20261219","urlbase":"/th?id=OHR.Day8","title":"T8"}]}"""
        server.enqueue(MockResponse().setResponseCode(200).setBody(page1))
        server.enqueue(MockResponse().setResponseCode(200).setBody(page2))

        val list = kotlinx.coroutines.runBlocking { repo.fetchRecent(maxItems = 16) }

        assertEquals(2, list.size)
        assertEquals("/th?id=OHR.Day1", list[0].key)
        assertEquals("/th?id=OHR.Day8", list[1].key)
    }
}
