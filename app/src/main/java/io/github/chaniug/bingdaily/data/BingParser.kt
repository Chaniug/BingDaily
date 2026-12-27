package io.github.chaniug.bingdaily.data

import org.json.JSONObject

object BingParser {
    fun parse(body: String): List<BingImage> {
        val root = JSONObject(body)
        val arr = root.optJSONArray("images") ?: return emptyList()
        val result = ArrayList<BingImage>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val urlbase = obj.optString("urlbase", "").trim()
            if (urlbase.isEmpty()) continue
            result.add(
                BingImage(
                    startDate = obj.optString("startdate", ""),
                    urlbase = urlbase,
                    title = obj.optString("title", ""),
                    copyright = obj.optString("copyright", ""),
                    copyrightLink = obj.optString("copyrightlink", ""),
                    hsh = obj.optString("hsh", ""),
                )
            )
        }
        return result
    }
}
