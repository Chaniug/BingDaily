package io.github.chaniug.bingdaily

import io.github.chaniug.bingdaily.data.BingImage
import io.github.chaniug.bingdaily.data.NasaApodParser
import io.github.chaniug.bingdaily.data.SourceId
import io.github.chaniug.bingdaily.data.UnsplashCatalog
import io.github.chaniug.bingdaily.data.WallpaperCategories
import io.github.chaniug.bingdaily.data.WallpaperItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MultiSourceCatalogTest {

    @Test
    fun nasaParserKeepsImagesOnlyAndCleansHtmlCredit() {
        val json = """
            [
              {
                "date": "2026-12-31",
                "title": "A Year of Launches",
                "media_type": "image",
                "explanation": "Rocket launches throughout the year.",
                "hdurl": "https://assets.science.nasa.gov/apod/launch.jpg",
                "url": "https://science.nasa.gov/image-article/apod-launch/",
                "copyright": "<a href=\"https://example.com/photog\">Steven Madow</a>",
                "permalink": "https://science.nasa.gov/image-article/apod-launch/"
              },
              {
                "date": "2026-12-30",
                "title": "Video of the Day",
                "media_type": "video",
                "url": "https://www.youtube.com/watch?v=abc"
              }
            ]
        """.trimIndent()

        val list = NasaApodParser.parse(json)
        assertEquals(1, list.size)
        val first = list[0]
        assertEquals(SourceId.NASA, first.source)
        assertEquals("nasa:2026-12-31", first.key)
        assertEquals(WallpaperCategories.NASA_LAUNCH, first.category)
        assertEquals("Steven Madow · NASA APOD", first.copyright)
        assertEquals("https://example.com/photog", first.copyrightLink)
        assertEquals("https://assets.science.nasa.gov/apod/launch.jpg", first.previewUrl)
    }

    @Test
    fun nasaClassifierCoversMainThemes() {
        assertEquals(WallpaperCategories.NASA_METEOR, WallpaperCategories.classifyNasa("Geminid Meteors over the Mountains"))
        assertEquals(WallpaperCategories.NASA_LAUNCH, WallpaperCategories.classifyNasa("A Year of Launches"))
        assertEquals(WallpaperCategories.NASA_NEBULA, WallpaperCategories.classifyNasa("The Orion Nebula"))
        assertEquals(WallpaperCategories.NASA_PLANET, WallpaperCategories.classifyNasa("The Rings and Moons of Uranus"))
        assertEquals(WallpaperCategories.NASA_EARTH, WallpaperCategories.classifyNasa("Aurora over Iceland"))
        assertEquals(WallpaperCategories.NASA_OTHER, WallpaperCategories.classifyNasa("Untitled Composition"))
    }

    @Test
    fun nasaClassifierSupportsChineseKeywords() {
        assertEquals(WallpaperCategories.NASA_METEOR, WallpaperCategories.classifyNasa("双子座流星雨"))
        assertEquals(WallpaperCategories.NASA_PLANET, WallpaperCategories.classifyNasa("火星表面的尘暴"))
    }

    @Test
    fun unsplashSelectIsDeterministicAndCategoryScoped() {
        val date = LocalDate.of(2027, 1, 1)
        val first = UnsplashCatalog.select(WallpaperCategories.UNSPLASH_CITY, limit = 8, date = date)
        val second = UnsplashCatalog.select(WallpaperCategories.UNSPLASH_CITY, limit = 8, date = date)
        assertEquals(first, second)
        assertTrue(first.isNotEmpty())
        assertTrue(first.all { it.source == SourceId.UNSPLASH && it.category == WallpaperCategories.UNSPLASH_CITY })
        assertTrue(first.all { it.key.startsWith("unsplash:") })

        val tomorrow = UnsplashCatalog.select(WallpaperCategories.UNSPLASH_CITY, limit = 8, date = date.plusDays(1))
        assertEquals(first.size, tomorrow.size)
        if (first.size > 1) assertFalse(first.map { it.key } == tomorrow.map { it.key })
    }

    @Test
    fun cacheKeysNeverCollideAcrossSources() {
        val bing = WallpaperItem.fromBing(
            BingImage("20270101", "/th?id=OHR.Test", "T", "C", "", "h"),
        )
        val unsplash = UnsplashCatalog.select(limit = 1).first()
        assertFalse(bing.key == unsplash.key)
        assertTrue(bing.key.startsWith("bing:"))
        assertTrue(unsplash.key.startsWith("unsplash:"))
    }
}
