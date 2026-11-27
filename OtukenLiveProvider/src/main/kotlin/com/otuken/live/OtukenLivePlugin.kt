package com.otuken.live

import android.content.Context
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin
import com.lagradost.cloudstream3.plugins.Plugin

@CloudstreamPlugin
class OtukenLivePlugin : Plugin() {
    override fun load(context: Context) {
        registerMainAPI(OtukenLiveProvider())
    }
}
