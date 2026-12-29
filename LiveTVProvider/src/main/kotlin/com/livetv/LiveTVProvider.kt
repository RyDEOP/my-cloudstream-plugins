package com.livetv

import com.lagradost.cloudstream3.HomePageResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.mainPageOf
import com.lagradost.cloudstream3.newHomePageResponse
import com.lagradost.cloudstream3.newLiveSearchResponse
import com.lagradost.cloudstream3.newLiveStreamLoadResponse
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.newExtractorLink
import java.net.URI

class LiveTVProvider : MainAPI() {
    override var mainUrl = "https://github.com/RyDEOP/my-cloudstream-plugins"
    override var name = "Live TV"
    override val supportedTypes = setOf(TvType.Live)
    override var lang = "en"
    override val hasMainPage = true

    private data class Channel(
        val id: String,
        val name: String,
        val fallbackUrl: String,
        val livePageUrl: String? = null,
        val posterUrl: String? = null
    )

    private data class ResolvedStream(
        val url: String,
        val referer: String? = null
    )

    private val channels = listOf(
        Channel(
            id = "newslive",
            name = "NEWSLIVE",
            fallbackUrl = "https://prideeast.thelegitpro.in/newslive/newslive/index.fmp4.m3u8",
            livePageUrl = "https://newslivetv.com/live-tv/",
            posterUrl = "https://newslivetv.com/wp-content/uploads/2022/07/news-live-logo-2-300x131.png"
        ),
        Channel(
            id = "dy365",
            name = "DY365",
            fallbackUrl = "https://cdn.smartstream.video/smartstream-us/dy365/dy365/playlist.m3u8",
            livePageUrl = "https://dy365live.com/live-tv"
        ),
        Channel(
            id = "pratidintime",
            name = "Pratidin Time",
            fallbackUrl = "https://server.thelegitpro.in/pratidintime/pratidintime/index.fmp4.m3u8",
            livePageUrl = "https://www.pratidintime.com/live-tv"
        ),
        Channel(
            id = "northeastlive",
            name = "Northeast Live",
            fallbackUrl = "https://server.thelegitpro.in/northeastlive/northeastlive/index.fmp4.m3u8",
            livePageUrl = "https://northeastlivetv.com/live-tv-2/"
        ),
        Channel(
            id = "tvriworld",
            name = "TVRI World",
            fallbackUrl = "https://ott-balancer.tvri.go.id/live/eds/TVRIWorld/hls/TVRIWorld.m3u8"
        ),
        Channel(
            id = "aajtak",
            name = "AajTak HD",
            fallbackUrl = "https://feeds.intoday.in/aajtak/api/aajtakhd/master.m3u8"
        ),
        Channel(
            id = "ndtv24x7",
            name = "NDTV 24x7",
            fallbackUrl = "https://ndtvindiaelemarchana.akamaized.net/hls/live/2003679/ndtvindia/master.m3u8"
        ),
        Channel(
            id = "republictv",
            name = "Republic TV",
            fallbackUrl = "https://samsung-republictv.amagi.tv/ts-ap-s1-n1/playlist/samsungin-republictv-samsungindia/playlist.m3u8"
        ),
        Channel(
            id = "indiatoday",
            name = "India Today",
            fallbackUrl = "https://indiatodaylive.akamaized.net/hls/live/2014320/indiatoday/indiatodaylive/playlist.m3u8"
        ),
        Channel(
            id = "animeallday",
            name = "Anime All Day",
            fallbackUrl = "https://jmp2.uk/stvp-USAJ3504502A"
        ),
        Channel(
            id = "vividhbharati",
            name = "Vividh Bharati",
            fallbackUrl = "https://air.pc.cdn.bitgravity.com/air/live/pbaudio001/playlist.m3u8"
        )
    )

    override val mainPage = mainPageOf(
        "all" to "Channels"
    )

    private fun channelKey(id: String) = "$mainUrl/channel/$id"

    private fun findChannel(urlOrId: String): Channel? {
        val id = urlOrId.substringAfterLast("/")
        return channels.find { it.id == id || it.fallbackUrl == urlOrId }
    }

    private fun Channel.toSearchResponse(): SearchResponse {
        return newLiveSearchResponse(name, channelKey(id), TvType.Live) {
            this.posterUrl = this@toSearchResponse.posterUrl
        }
    }

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val items = channels.map { it.toSearchResponse() }
        return newHomePageResponse(request.name, items, hasNext = false)
    }

    override suspend fun search(query: String): List<SearchResponse> {
        return channels
            .filter { it.name.contains(query, ignoreCase = true) }
            .map { it.toSearchResponse() }
    }

    override suspend fun load(url: String): LoadResponse {
        val channel = findChannel(url)
        val title = channel?.name ?: "Live Channel"
        return newLiveStreamLoadResponse(title, url, url) {
            this.posterUrl = channel?.posterUrl
        }
    }

    private suspend fun resolveFromLivePage(livePageUrl: String): ResolvedStream? {
        return try {
            val response = app.get(livePageUrl, timeout = 10)
            val doc = response.document

            // 1. Flussonic embed iframe (NEWSLIVE, Pratidin Time, Northeast Live)
            val embedSrc = doc.selectFirst("iframe[src*=embed.html]")?.attr("src")
            if (!embedSrc.isNullOrBlank()) {
                val embedUrl = URI(livePageUrl).resolve(embedSrc).toString()
                val embedHtml = app.get(embedUrl, referer = livePageUrl, timeout = 10).text
                val streamName = Regex(""""streamName"\s*:\s*"([^"]+)"""")
                    .find(embedHtml)
                    ?.groupValues
                    ?.getOrNull(1)
                val uri = URI(embedUrl)
                val m3u8Url = if (!streamName.isNullOrBlank()) {
                    "${uri.scheme}://${uri.authority}/$streamName/index.m3u8"
                } else {
                    embedUrl.substringBeforeLast("/") + "/index.m3u8"
                }
                return ResolvedStream(url = m3u8Url, referer = embedUrl)
            }

            // 2. Direct <video>/<source> or embedded .m3u8 URL (DY365, etc.)
            val sourceTagUrl = doc.selectFirst("source[src*=.m3u8], video[src*=.m3u8]")?.attr("src")
            val rawM3u8 = if (!sourceTagUrl.isNullOrBlank()) {
                sourceTagUrl
            } else {
                Regex("""https?://[^"'\s<>]+\.m3u8[^"'\s<>]*""")
                    .find(response.text)
                    ?.value
            }

            if (!rawM3u8.isNullOrBlank()) {
                ResolvedStream(
                    url = URI(livePageUrl).resolve(rawM3u8).toString(),
                    referer = livePageUrl
                )
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val channel = findChannel(data)
        val title = channel?.name ?: name
        val dynamic = channel?.livePageUrl?.let { resolveFromLivePage(it) }

        if (dynamic != null) {
            callback.invoke(
                newExtractorLink(
                    source = name,
                    name = title,
                    url = dynamic.url,
                    type = ExtractorLinkType.M3U8
                ) {
                    if (!dynamic.referer.isNullOrBlank()) {
                        this.referer = dynamic.referer
                    }
                    this.quality = Qualities.Unknown.value
                }
            )
        }

        val fallback = channel?.fallbackUrl ?: data
        if (dynamic == null || dynamic.url != fallback) {
            callback.invoke(
                newExtractorLink(
                    source = name,
                    name = if (dynamic != null) "$title (Backup)" else title,
                    url = fallback,
                    type = ExtractorLinkType.M3U8
                ) {
                    this.quality = Qualities.Unknown.value
                }
            )
        }
        return true
    }
}
