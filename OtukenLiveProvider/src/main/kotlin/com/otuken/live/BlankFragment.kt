package com.otuken.live

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class BlankFragment(private val plugin: OtukenLivePlugin) : BottomSheetDialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val ctx = requireContext()
        val prefs = ctx.getSharedPreferences("otuken_xtream_prefs", Context.MODE_PRIVATE)

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#141416"))
            setPadding(48, 48, 48, 64)
        }

        fun addLabel(title: String) {
            root.addView(TextView(ctx).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 14f
                setPadding(0, 16, 0, 8)
            })
        }

        fun addInput(hintText: String, initialValue: String, isPassword: Boolean = false): EditText {
            return EditText(ctx).apply {
                hint = hintText
                setText(initialValue)
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)
                setBackgroundColor(Color.parseColor("#222226"))
                setPadding(28, 24, 28, 24)
                if (isPassword) {
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                }
                root.addView(this)
            }
        }

        addLabel("Sunucu Adresi (ornek: http://192.168.1.50:8080)")
        val urlInput = addInput(
            "http://SUNUCU_IP:PORT",
            prefs.getString("base_url", "") ?: ""
        )

        addLabel("Kullanici Adi")
        val userInput = addInput(
            "kullanici_adi",
            prefs.getString("username", "") ?: ""
        )

        addLabel("Sifre")
        val passInput = addInput(
            "sifre",
            prefs.getString("password", "") ?: "",
            isPassword = true
        )

        val saveBtn = Button(ctx).apply {
            text = "Kaydet"
            setBackgroundColor(Color.parseColor("#2E6F40"))
            setTextColor(Color.WHITE)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 36
            }
            layoutParams = lp
            setOnClickListener {
                val cleanUrl = urlInput.text.toString().trim().removeSuffix("/")
                val cleanUser = userInput.text.toString().trim()
                val cleanPass = passInput.text.toString().trim()

                prefs.edit()
                    .putString("base_url", cleanUrl)
                    .putString("username", cleanUser)
                    .putString("password", cleanPass)
                    .apply()

                Toast.makeText(ctx, "Ayarlar kaydedildi", Toast.LENGTH_SHORT).show()
                dismiss()
            }
        }
        root.addView(saveBtn)

        return root
    }
}
