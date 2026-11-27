package com.otuken.live

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.Qualities

class OtukenLiveProvider : MainAPI() {
    override var mainUrl = "https://example.com"
    override var name = "OtukenLive"
    override val hasMainPage = true
    override var lang = "tr"
    override val supportedTypes = setOf(TvType.Live)

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val channels = listOf(
            newLiveSearchResponse(
                name = "Örnek Kanal 1",
                url = "$mainUrl/kanal1.m3u8",
                type = TvType.Live
            ) {
                this.posterUrl = null
            }
        )

        val homeList = HomePageList(
            name = request.name.ifBlank { "Canlı Yayınlar" },
            list = channels,
            isHorizontalImages = true
        )

        return HomePageResponse(
            list = listOf(homeList),
            hasNext = false
        )
    }

    override suspend fun search(query: String): List<SearchResponse> {
        val sample = listOf(
            newLiveSearchResponse(
                name = "Örnek Kanal 1",
                url = "$mainUrl/kanal1.m3u8",
                type = TvType.Live
            )
        )
        return sample.filter { it.name.contains(query, ignoreCase = true) }
    }

    override suspend fun load(url: String): LoadResponse {
        return newLiveStreamLoadResponse(
            name = "Canlı Yayın",
            url = url,
            dataUrl = url
        ) {
            this.plot = "OtukenLive canlı yayın akışı"
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        callback.invoke(
            ExtractorLink(
                source = this.name,
                name = this.name,
                url = data,
                referer = mainUrl,
                quality = Qualities.Unknown.value,
                isM3u8 = data.contains(".m3u8", ignoreCase = true)
            )
        )
        return true
    }
}
