package com.otuken.live

import android.app.AlertDialog
import android.content.Context
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin
import com.lagradost.cloudstream3.plugins.Plugin

@CloudstreamPlugin
class OtukenLivePlugin : Plugin() {
    override fun load(context: Context) {
        registerMainAPI(OtukenLiveProvider())

        openSettings = { ctx ->
            showSettingsDialog(ctx)
        }
    }

    private fun showSettingsDialog(context: Context) {
        val prefs = context.getSharedPreferences("otuken_live_prefs", Context.MODE_PRIVATE)
        val density = context.resources.displayMetrics.density
        val pad = (16 * density).toInt()

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        fun makeInput(hint: String, value: String, isPassword: Boolean = false): EditText {
            return EditText(context).apply {
                this.hint = hint
                setText(value)
                if (isPassword) {
                    inputType = android.text.InputType.TYPE_CLASS_TEXT or
                        android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                }
            }
        }

        val etXtreamUrl = makeInput("Xtream URL (http://sunucu:port)", prefs.getString("xtream_url", "") ?: "")
        val etXtreamUser = makeInput("Xtream Kullanıcı Adı", prefs.getString("xtream_user", "") ?: "")
        val etXtreamPass = makeInput("Xtream Şifre", prefs.getString("xtream_pass", "") ?: "", isPassword = true)
        val etM3uUrl = makeInput("Yedek M3U / M3U8 URL", prefs.getString("m3u_url", "") ?: "")

        container.addView(etXtreamUrl)
        container.addView(etXtreamUser)
        container.addView(etXtreamPass)
        container.addView(etM3uUrl)

        AlertDialog.Builder(context)
            .setTitle("OtukenLive Ayarları")
            .setView(container)
            .setPositiveButton("Kaydet") { _, _ ->
                prefs.edit()
                    .putString("xtream_url", etXtreamUrl.text.toString().trim())
                    .putString("xtream_user", etXtreamUser.text.toString().trim())
                    .putString("xtream_pass", etXtreamPass.text.toString().trim())
                    .putString("m3u_url", etM3uUrl.text.toString().trim())
                    .apply()
                Toast.makeText(context, "Ayarlar kaydedildi", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
}
