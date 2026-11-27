package com.otuken.live

import android.content.Context
import com.fasterxml.jackson.annotation.JsonProperty
import com.lagradost.cloudstream3.HomePageList
import com.lagradost.cloudstream3.HomePageResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.newLiveSearchResponse
import com.lagradost.cloudstream3.newLiveStreamLoadResponse
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.newExtractorLink

class OtukenLiveProvider(private val plugin: OtukenLivePlugin) : MainAPI() {
    override var mainUrl = "http://localhost:8080"
    override var name = "Otuken Live"
    override val supportedTypes = setOf(TvType.Live)
    override var lang = "tr"
    override val hasMainPage = true

    data class XtreamConfig(
        val baseUrl: String,
        val username: String,
        val password: String
    )

    data class LiveCategory(
        @JsonProperty("category_id") val categoryId: String? = null,
        @JsonProperty("category_name") val categoryName: String? = null
    )

    data class LiveStream(
        @JsonProperty("num") val num: Int? = null,
        @JsonProperty("name") val name: String? = null,
        @JsonProperty("stream_type") val streamType: String? = null,
        @JsonProperty("stream_id") val streamId: Int? = null,
        @JsonProperty("stream_icon") val streamIcon: String? = null,
        @JsonProperty("category_id") val categoryId: String? = null
    )

    private fun getConfig(): XtreamConfig? {
        val ctx: Context = plugin.activity ?: return null
        val prefs = ctx.getSharedPreferences("otuken_xtream_prefs", Context.MODE_PRIVATE)
        val baseUrl = prefs.getString("base_url", "")?.trim()?.removeSuffix("/") ?: ""
        val user = prefs.getString("username", "")?.trim() ?: ""
        val pass = prefs.getString("password", "")?.trim() ?: ""
        if (baseUrl.isBlank() || user.isBlank() || pass.isBlank()) return null
        return XtreamConfig(baseUrl, user, pass)
    }

    private fun apiUrl(cfg: XtreamConfig, action: String, extra: String = ""): String {
        val baseApi = "${cfg.baseUrl}/player_api.php?username=${cfg.username}&password=${cfg.password}&action=$action"
        return if (extra.isBlank()) baseApi else "$baseApi&$extra"
    }

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val cfg = getConfig() ?: return newHomePageResponse(emptyList())
        val categories = app.get(apiUrl(cfg, "get_live_categories")).parsedSafe<List<LiveCategory>>().orEmpty()
        val streams = app.get(apiUrl(cfg, "get_live_streams")).parsedSafe<List<LiveStream>>().orEmpty()

        val lists = categories.mapNotNull { cat ->
            val catId = cat.categoryId ?: return@mapNotNull null
            val catName = cat.categoryName?.takeIf { it.isNotBlank() } ?: "Kategori $catId"
            val items = streams
                .filter { it.categoryId == catId && it.streamId != null && !it.name.isNullOrBlank() }
                .map { item ->
                    val streamUrl = "${cfg.baseUrl}/live/${cfg.username}/${cfg.password}/${item.streamId}.m3u8"
                    newLiveSearchResponse(
                        name = item.name!!,
                        url = streamUrl,
                        type = TvType.Live
                    ) {
                        posterUrl = item.streamIcon?.takeIf { it.isNotBlank() }
                    }
                }
            if (items.isEmpty()) null else HomePageList(catName, items, isHorizontalImages = true)
        }

        return newHomePageResponse(lists)
    }

    override suspend fun search(query: String): List<SearchResponse> {
        val cfg = getConfig() ?: return emptyList()
        val streams = app.get(apiUrl(cfg, "get_live_streams")).parsedSafe<List<LiveStream>>().orEmpty()
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()

        return streams
            .filter { it.streamId != null && it.name?.lowercase()?.contains(q) == true }
            .map { item ->
                val streamUrl = "${cfg.baseUrl}/live/${cfg.username}/${cfg.password}/${item.streamId}.m3u8"
                newLiveSearchResponse(
                    name = item.name!!,
                    url = streamUrl,
                    type = TvType.Live
                ) {
                    posterUrl = item.streamIcon?.takeIf { it.isNotBlank() }
                }
            }
    }

    override suspend fun load(url: String): LoadResponse {
        val cfg = getConfig()
        val streams = if (cfg != null) {
            app.get(apiUrl(cfg, "get_live_streams")).parsedSafe<List<LiveStream>>().orEmpty()
        } else {
            emptyList()
        }
        val matched = streams.firstOrNull { stream ->
            cfg != null && stream.streamId != null &&
                "${cfg.baseUrl}/live/${cfg.username}/${cfg.password}/${stream.streamId}.m3u8" == url
        }

        return newLiveStreamLoadResponse(
            name = matched?.name ?: "Canli Yayin",
            url = url,
            dataUrl = url
        ) {
            posterUrl = matched?.streamIcon?.takeIf { it.isNotBlank() }
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        if (data.isBlank()) return false
        callback(
            newExtractorLink(
                source = name,
                name = name,
                url = data,
                type = ExtractorLinkType.M3U8
            ) {
                quality = Qualities.Unknown.value
            }
        )
        return true
    }
}
