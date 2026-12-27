package com.example.metrokeyboard

import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val d = resources.displayMetrics.density
        val pad = (16 * d).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF000000.toInt())
            setPadding(pad, pad, pad, pad)
        }

        fun label(text: String) = TextView(this).apply {
            this.text = text
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 15f
            setPadding(0, (12 * d).toInt(), 0, (6 * d).toInt())
        }

        root.addView(TextView(this).apply {
            text = "Metro Keyboard"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 24f
        })

        root.addView(Button(this).apply {
            text = "Open Android Input Method Settings"
            setBackgroundColor(KeyboardPrefs.accentColor(this@SettingsActivity))
            setTextColor(0xFFFFFFFF.toInt())
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
        })

        root.addView(label("Accent Color"))
        val swatchRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        KeyboardPrefs.ACCENT_PRESETS.forEach { (name, color) ->
            val btn = Button(this).apply {
                text = name.take(3)
                setTextColor(0xFFFFFFFF.toInt())
                background = ColorDrawable(color)
                layoutParams = LinearLayout.LayoutParams(0, (44 * d).toInt(), 1f).apply {
                    setMargins(4, 0, 4, 0)
                }
                setOnClickListener { KeyboardPrefs.setAccentColor(this@SettingsActivity, color) }
            }
            swatchRow.addView(btn)
        }
        root.addView(swatchRow)

        val heightLabel = label("Key Row Height: ${KeyboardPrefs.rowHeightDp(this)} dp")
        root.addView(heightLabel)
        root.addView(SeekBar(this).apply {
            max = 34
            progress = KeyboardPrefs.rowHeightDp(this@SettingsActivity) - 40
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    val dp = value + 40
                    KeyboardPrefs.setRowHeightDp(this@SettingsActivity, dp)
                    heightLabel.text = "Key Row Height: $dp dp"
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        val widthLabel = label("Side Inset (Width): ${KeyboardPrefs.widthInsetDp(this)} dp")
        root.addView(widthLabel)
        root.addView(SeekBar(this).apply {
            max = 48
            progress = KeyboardPrefs.widthInsetDp(this@SettingsActivity)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    KeyboardPrefs.setWidthInsetDp(this@SettingsActivity, value)
                    widthLabel.text = "Side Inset (Width): $value dp"
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        root.addView(Switch(this).apply {
            text = "Spacebar Cursor Glide (Dot)"
            isChecked = KeyboardPrefs.isCursorGlideEnabled(this@SettingsActivity)
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, (12 * d).toInt(), 0, (6 * d).toInt())
            setOnCheckedChangeListener { _, checked ->
                KeyboardPrefs.setCursorGlideEnabled(this@SettingsActivity, checked)
            }
        })

        root.addView(Switch(this).apply {
            text = "Swipe Left on Backspace to Delete"
            isChecked = KeyboardPrefs.isSwipeDeleteEnabled(this@SettingsActivity)
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, (6 * d).toInt(), 0, (6 * d).toInt())
            setOnCheckedChangeListener { _, checked ->
                KeyboardPrefs.setSwipeDeleteEnabled(this@SettingsActivity, checked)
            }
        })

        setContentView(
            root,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
    }
}
