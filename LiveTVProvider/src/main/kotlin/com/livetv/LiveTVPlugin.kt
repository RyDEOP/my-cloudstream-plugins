package com.livetv

import android.content.Context
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin
import com.lagradost.cloudstream3.plugins.Plugin

@CloudstreamPlugin
class LiveTVPlugin : Plugin() {
    override fun load(context: Context) {
        registerMainAPI(LiveTVProvider())
    }
}
