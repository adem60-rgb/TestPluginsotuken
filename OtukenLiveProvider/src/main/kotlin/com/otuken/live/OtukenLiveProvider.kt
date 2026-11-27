package com.otuken.live

import android.content.Context
import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.AcraApplication.Companion.context as appContext
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.newExtractorLink
import org.json.JSONArray
import org.json.JSONObject

data class LiveChannel(
    val name: String,
    val streamUrl: String,
    val group: String = "Canlı Yayın",
    val logo: String? = null
)

class OtukenLiveProvider : MainAPI() {
    override var mainUrl = "https://example.com"
    override var name = "OtukenLive"
    override val hasMainPage = true
    override var lang = "tr"
    override val supportedTypes = setOf(TvType.Live)

    private var cachedChannels: List<LiveChannel> = emptyList()
    private var lastConfigKey: String = ""

    private fun readConfig(): Quad<String, String, String, String> {
        val ctx = appContext ?: return Quad("", "", "", "")
        val prefs = ctx.getSharedPreferences("otuken_live_prefs", Context.MODE_PRIVATE)
        val xUrl = prefs.getString("xtream_url", "")?.trim().orEmpty()
        val xUser = prefs.getString("xtream_user", "")?.trim().orEmpty()
        val xPass = prefs.getString("xtream_pass", "")?.trim().orEmpty()
        val m3u = prefs.getString("m3u_url", "")?.trim().orEmpty()
        return Quad(xUrl, xUser, xPass, m3u)
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private suspend fun getChannels(): List<LiveChannel> {
        val (xtreamUrl, xtreamUser, xtreamPass, m3uUrl) = readConfig()
        val configKey = "$xtreamUrl|$xtreamUser|$xtreamPass|$m3uUrl"

        if (configKey == lastConfigKey && cachedChannels.isNotEmpty()) {
            return cachedChannels
        }

        lastConfigKey = configKey
        cachedChannels = emptyList()

        val xtreamChannels = loadFromXtream(xtreamUrl, xtreamUser, xtreamPass)
        if (xtreamChannels.isNotEmpty()) {
            cachedChannels = xtreamChannels
            return xtreamChannels
        }

        val m3uChannels = loadFromM3u(m3uUrl)
        if (m3uChannels.isNotEmpty()) {
            cachedChannels = m3uChannels
            return m3uChannels
        }

        return emptyList()
    }

    private suspend fun loadFromXtream(baseUrl: String, user: String, pass: String): List<LiveChannel> {
        val base = baseUrl.trimEnd('/')
        if (base.isBlank() || user.isBlank() || pass.isBlank()) {
            return emptyList()
        }

        return try {
            val apiUrl = "$base/player_api.php?username=$user&password=$pass&action=get_live_streams"
            val body = app.get(apiUrl).text
            val array = JSONArray(body)
            val result = mutableListOf<LiveChannel>()

            for (i in 0 until array.length()) {
                val obj: JSONObject = array.optJSONObject(i) ?: continue
                val streamId = obj.optInt("stream_id", -1)
                val title = obj.optString("name", "").trim()
                if (streamId <= 0 || title.isBlank()) continue

                val logo = obj.optString("stream_icon", "").takeIf { it.isNotBlank() }
                val group = obj.optString("category_name", "").ifBlank { "Xtream Canlı" }
                val streamUrl = "$base/live/$user/$pass/$streamId.ts"

                result.add(
                    LiveChannel(
                        name = title,
                        streamUrl = streamUrl,
                        group = group,
                        logo = logo
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun loadFromM3u(m3uUrl: String): List<LiveChannel> {
        if (m3uUrl.isBlank()) return emptyList()

        return try {
            val content = app.get(m3uUrl).text
            val lines = content.lines()
            val result = mutableListOf<LiveChannel>()

            var pendingName: String? = null
            var pendingGroup = "M3U Canlı"
            var pendingLogo: String? = null

            for (rawLine in lines) {
                val line = rawLine.trim()
                if (line.isEmpty()) continue

                if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                    val commaIdx = line.lastIndexOf(',')
                    pendingName = if (commaIdx != -1 && commaIdx + 1 < line.length) {
                        line.substring(commaIdx + 1).trim()
                    } else {
                        "İsimsiz Kanal"
                    }

                    pendingGroup = Regex("""group-title="([^"]*)"""", RegexOption.IGNORE_CASE)
                        .find(line)?.groupValues?.getOrNull(1)?.trim()
                        .orEmpty().ifBlank { "M3U Canlı" }

                    pendingLogo = Regex("""tvg-logo="([^"]*)"""", RegexOption.IGNORE_CASE)
                        .find(line)?.groupValues?.getOrNull(1)?.trim()
                        ?.takeIf { it.isNotBlank() }
                } else if (!line.startsWith("#")) {
                    val name = pendingName ?: continue
                    result.add(
                        LiveChannel(
                            name = name,
                            streamUrl = line,
                            group = pendingGroup,
                            logo = pendingLogo
                        )
                    )
                    pendingName = null
                    pendingGroup = "M3U Canlı"
                    pendingLogo = null
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val channels = getChannels()
        val grouped = channels.groupBy { it.group }

        val homeLists = if (grouped.isNotEmpty()) {
            grouped.entries.take(15).map { (groupName, items) ->
                HomePageList(
                    name = groupName,
                    list = items.map { ch ->
                        newLiveSearchResponse(
                            name = ch.name,
                            url = ch.streamUrl,
                            type = TvType.Live
                        ) {
                            this.posterUrl = ch.logo
                        }
                    },
                    isHorizontalImages = true
                )
            }
        } else {
            emptyList()
        }

        return newHomePageResponse(homeLists, hasNext = false)
    }

    override suspend fun search(query: String): List<SearchResponse> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()

        return getChannels()
            .filter { it.name.contains(q, ignoreCase = true) || it.group.contains(q, ignoreCase = true) }
            .map { ch ->
                newLiveSearchResponse(
                    name = ch.name,
                    url = ch.streamUrl,
                    type = TvType.Live
                ) {
                    this.posterUrl = ch.logo
                }
            }
    }

    override suspend fun load(url: String): LoadResponse {
        val channel = getChannels().firstOrNull { it.streamUrl == url }
        val title = channel?.name ?: "Canlı Yayın"
        return newLiveStreamLoadResponse(
            name = title,
            url = url,
            dataUrl = url
        ) {
            this.posterUrl = channel?.logo
            this.plot = channel?.group ?: "OtukenLive canlı yayın akışı"
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        if (data.isBlank()) return false

        callback.invoke(
            newExtractorLink(
                source = this.name,
                name = this.name,
                url = data
            ) {
                this.referer = mainUrl
                this.quality = Qualities.Unknown.value
            }
        )
        return true
    }
}
