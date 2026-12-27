package io.github.chaniug.bingdaily

import io.github.chaniug.bingdaily.data.BingParser
import io.github.chaniug.bingdaily.data.BingUrls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BingParserAndUrlsTest {
    private val sampleJson = """
        {
          "images": [
            {
              "startdate": "20261226",
              "url": "/th?id=OHR.GreenlandAurora_ZH-CN4310467098_1920x1080.jpg&pid=hp",
              "urlbase": "/th?id=OHR.GreenlandAurora_ZH-CN4310467098",
              "copyright": "北极光，伊卢利萨特上空，格陵兰岛 (© nevereverro/Getty Images)",
              "copyrightlink": "https://www.bing.com/search?q=aurora",
              "title": "冰山诞生的地方",
              "hsh": "abc123"
            },
            {
              "startdate": "20261225",
              "urlbase": "/th?id=OHR.DerbyshireSnow_ZH-CN5725497492",
              "copyright": "雪原",
              "title": "初雪",
              "hsh": "def456"
            },
            {
              "startdate": "20261224",
              "title": "缺少 urlbase 的脏数据应被跳过"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun parseValidEntriesAndSkipBroken() {
        val list = BingParser.parse(sampleJson)
        assertEquals(2, list.size)
        assertEquals("20261226", list[0].startDate)
        assertEquals("冰山诞生的地方", list[0].title)
        assertEquals("OHR.GreenlandAurora_ZH-CN4310467098_1080x1920.jpg", list[0].portraitUrl.removePrefix(BingUrls.DEFAULT_HOST + "/th?id="))
        assertEquals("/th?id=OHR.DerbyshireSnow_ZH-CN5725497492", list[1].urlbase)
    }

    @Test
    fun missingImagesArrayReturnsEmptyList() {
        assertTrue(BingParser.parse("{}").isEmpty())
    }

    @Test
    fun archiveUrlUsesPagedParameters() {
        assertEquals(
            "https://cn.bing.com/HPImageArchive.aspx?format=js&idx=8&n=8&mkt=zh-CN&setlang=zh-Hans",
            BingUrls.archiveUrl(idx = 8, count = 8),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun archiveUrlRejectsOverEightItems() {
        BingUrls.archiveUrl(idx = 0, count = 16)
    }

    @Test
    fun candidatesPutNativePortraitFirstThenUhdFallback() {
        val urls = BingUrls.candidates("/th?id=OHR.Test", host = "https://example.test")
        assertEquals(2, urls.size)
        assertEquals("https://example.test/th?id=OHR.Test_1080x1920.jpg", urls[0])
        assertEquals("https://example.test/th?id=OHR.Test_UHD.jpg", urls[1])
    }
}
