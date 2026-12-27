package com.example.metrokeyboard

import android.annotation.SuppressLint
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils

class MetroInputMethodService : InputMethodService() {

    private var isShifted = false
    private var isSymbolMode = false
    private var sizePresetIndex = 0
    private val currentWord = StringBuilder()

    private lateinit var rootFrame: FrameLayout
    private lateinit var keyboardRoot: LinearLayout
    private lateinit var glideDot: View
    private lateinit var btnAccent: TextView
    private lateinit var btnGlideToggle: TextView
    private lateinit var btnSizeCycle: TextView
    private lateinit var candViews: List<TextView>
    private lateinit var row1: LinearLayout
    private lateinit var row2: LinearLayout
    private lateinit var row3: LinearLayout
    private lateinit var row4: LinearLayout

    private val sizePresets = listOf(
        52 to 4,   // Default
        62 to 4,   // Tall
        56 to 36   // One-handed / narrower
    )

    private val alphaRow1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    private val alphaRow2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    private val alphaRow3 = listOf("z", "x", "c", "v", "b", "n", "m")

    private val symRow1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    private val symRow2 = listOf("@", "#", "$", "%", "&", "*", "-", "+", "/")
    private val symRow3 = listOf("(", ")", "\"", "'", ":", ";", "?")

    private val dictionary = listOf(
        "happy", "happened", "happens", "hello", "help", "here", "home",
        "good", "great", "going", "metro", "windows", "phone", "keyboard"
    )

    @SuppressLint("InflateParams")
    override fun onCreateInputView(): View {
        rootFrame = layoutInflater.inflate(R.layout.keyboard_view, null) as FrameLayout
        keyboardRoot = rootFrame.findViewById(R.id.keyboardRoot)
        glideDot = rootFrame.findViewById(R.id.glideDot)
        btnAccent = rootFrame.findViewById(R.id.btnAccent)
        btnGlideToggle = rootFrame.findViewById(R.id.btnGlideToggle)
        btnSizeCycle = rootFrame.findViewById(R.id.btnSizeCycle)

        candViews = listOf(
            rootFrame.findViewById(R.id.cand1),
            rootFrame.findViewById(R.id.cand2),
            rootFrame.findViewById(R.id.cand3)
        )
        row1 = rootFrame.findViewById(R.id.row1)
        row2 = rootFrame.findViewById(R.id.row2)
        row3 = rootFrame.findViewById(R.id.row3)
        row4 = rootFrame.findViewById(R.id.row4)

        candViews.forEach { tv ->
            tv.setOnClickListener {
                val word = tv.text?.toString().orEmpty()
                if (word.isNotEmpty()) commitSuggestion(word)
            }
        }

        btnAccent.setOnClickListener {
            val presets = KeyboardPrefs.ACCENT_PRESETS
            val current = KeyboardPrefs.accentColor(this)
            val idx = presets.indexOfFirst { it.second == current }
            val next = presets[(idx + 1) % presets.size].second
            KeyboardPrefs.setAccentColor(this, next)
            syncHeaderControls()
            rebuildKeys()
        }

        btnGlideToggle.setOnClickListener {
            val next = !KeyboardPrefs.isCursorGlideEnabled(this)
            KeyboardPrefs.setCursorGlideEnabled(this, next)
            if (!next) glideDot.visibility = View.GONE
            syncHeaderControls()
        }

        btnSizeCycle.setOnClickListener {
            sizePresetIndex = (sizePresetIndex + 1) % sizePresets.size
            val (h, inset) = sizePresets[sizePresetIndex]
            KeyboardPrefs.setRowHeightDp(this, h)
            KeyboardPrefs.setWidthInsetDp(this, inset)
            applyDimensions()
        }

        syncHeaderControls()
        applyDimensions()
        rebuildKeys()
        return rootFrame
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        currentWord.clear()
        glideDot.visibility = View.GONE
        syncHeaderControls()
        applyDimensions()
        updateCandidates()
    }

    private fun accentColor(): Int = KeyboardPrefs.accentColor(this)

    private fun solidDrawable(color: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
    }

    private fun syncHeaderControls() {
        val accent = accentColor()
        btnAccent.setTextColor(accent)

        val glideOn = KeyboardPrefs.isCursorGlideEnabled(this)
        btnGlideToggle.background = if (glideOn) {
            solidDrawable(ColorUtils.setAlphaComponent(accent, 210))
        } else {
            ContextCompat.getDrawable(this, R.drawable.key_bg_normal)
        }

        btnSizeCycle.background = ContextCompat.getDrawable(this, R.drawable.key_bg_normal)
        glideDot.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(accent)
        }
    }

    private fun applyDimensions() {
        val d = resources.displayMetrics.density
        val insetPx = (KeyboardPrefs.widthInsetDp(this) * d).toInt()
        val rowHeightPx = (KeyboardPrefs.rowHeightDp(this) * d).toInt()
        val padSide = (4 * d).toInt() + insetPx

        keyboardRoot.setPadding(padSide, (4 * d).toInt(), padSide, (6 * d).toInt())
        listOf(row1, row2, row3, row4).forEach { row ->
            val lp = row.layoutParams as LinearLayout.LayoutParams
            lp.height = rowHeightPx
            row.layoutParams = lp
        }
    }

    private fun rebuildKeys() {
        row1.removeAllViews()
        row2.removeAllViews()
        row3.removeAllViews()
        row4.removeAllViews()

        val r1 = if (isSymbolMode) symRow1 else alphaRow1
        val r2 = if (isSymbolMode) symRow2 else alphaRow2
        val r3 = if (isSymbolMode) symRow3 else alphaRow3

        r1.forEach { ch -> row1.addView(makeKey(formatCase(ch), 1f) { commitChar(formatCase(ch)) }) }
        r2.forEach { ch -> row2.addView(makeKey(formatCase(ch), 1f) { commitChar(formatCase(ch)) }) }

        row3.addView(
            makeKey("↑", 1.4f, active = isShifted) {
                isShifted = !isShifted
                rebuildKeys()
            }
        )
        r3.forEach { ch -> row3.addView(makeKey(formatCase(ch), 1f) { commitChar(formatCase(ch)) }) }
        row3.addView(makeBackspaceKey())

        row4.addView(
            makeKey(if (isSymbolMode) "ABC" else "&123", 1.5f, active = isSymbolMode) {
                isSymbolMode = !isSymbolMode
                rebuildKeys()
            }
        )
        row4.addView(makeKey("☺", 1.2f) { commitChar("☺") })
        row4.addView(makeKey(",", 1.1f) { commitPunctuation(",") })
        row4.addView(makeSpaceKey())
        row4.addView(makeKey(".", 1.1f) { commitPunctuation(".") })
        row4.addView(makeKey("↵", 1.6f) { handleEnter() })
    }

    private fun formatCase(ch: String): String =
        if (!isSymbolMode && isShifted) ch.uppercase() else ch

    @SuppressLint("ClickableViewAccessibility")
    private fun makeKey(
        label: String,
        weight: Float,
        active: Boolean = false,
        onClick: () -> Unit
    ): TextView {
        val baseColor = if (active) ColorUtils.setAlphaComponent(accentColor(), 170) else 0xFF2D2D2D.toInt()
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            textSize = if (label == "space") 16f else 20f
            background = solidDrawable(baseColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.background = solidDrawable(accentColor())
                        playKeyClick()
                    }
                    MotionEvent.ACTION_UP -> {
                        v.background = solidDrawable(baseColor)
                        v.performClick()
                        onClick()
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        v.background = solidDrawable(baseColor)
                    }
                }
                true
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun makeBackspaceKey(): TextView {
        val stepPx = 28f * resources.displayMetrics.density
        var downX = 0f
        var lastStepX = 0f
        var swiped = false

        return TextView(this).apply {
            text = "⌫"
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 20f
            background = solidDrawable(0xFF2D2D2D.toInt())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.4f).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX
                        lastStepX = event.rawX
                        swiped = false
                        v.background = solidDrawable(accentColor())
                        playKeyClick()
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (KeyboardPrefs.isSwipeDeleteEnabled(this@MetroInputMethodService)) {
                            val delta = lastStepX - event.rawX
                            if (delta >= stepPx) {
                                swiped = true
                                lastStepX = event.rawX
                                deletePreviousWordChunk()
                            }
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.background = solidDrawable(0xFF2D2D2D.toInt())
                        if (event.action == MotionEvent.ACTION_UP && !swiped) {
                            v.performClick()
                            handleBackspace()
                        }
                    }
                }
                true
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun makeSpaceKey(): TextView {
        val stepPx = 24f * resources.displayMetrics.density
        var downX = 0f
        var lastStepX = 0f
        var gliding = false

        return TextView(this).apply {
            text = "space"
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 16f
            background = solidDrawable(0xFF2D2D2D.toInt())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 4.2f).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnTouchListener { v, event ->
                val glideEnabled = KeyboardPrefs.isCursorGlideEnabled(this@MetroInputMethodService)
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX
                        lastStepX = event.rawX
                        gliding = false
                        v.background = solidDrawable(accentColor())
                        playKeyClick()
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (glideEnabled) {
                            val totalDx = event.rawX - downX
                            if (kotlin.math.abs(totalDx) > stepPx * 0.6f) {
                                gliding = true
                                glideDot.visibility = View.VISIBLE
                                val maxShift = (rootFrame.width * 0.35f).coerceAtLeast(60f)
                                glideDot.translationX = totalDx.coerceIn(-maxShift, maxShift)
                            }
                            val stepDx = event.rawX - lastStepX
                            if (kotlin.math.abs(stepDx) >= stepPx) {
                                val keyCode = if (stepDx > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                                sendDpad(keyCode)
                                lastStepX = event.rawX
                            }
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.background = solidDrawable(0xFF2D2D2D.toInt())
                        glideDot.visibility = View.GONE
                        glideDot.translationX = 0f
                        if (event.action == MotionEvent.ACTION_UP && !gliding) {
                            v.performClick()
                            commitSpace()
                        }
                    }
                }
                true
            }
        }
    }

    private fun sendDpad(keyCode: Int) {
        val ic = currentInputConnection ?: return
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    private fun deletePreviousWordChunk() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        if (before.isEmpty()) return
        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
        val toDelete = (before.length - idx).coerceAtLeast(1)
        ic.deleteSurroundingText(toDelete, 0)
        currentWord.clear()
        updateCandidates()
    }

    private fun playKeyClick() {
        val audio = getSystemService(AUDIO_SERVICE) as? AudioManager
        audio?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.35f)
    }

    private fun commitChar(ch: String) {
        currentInputConnection?.commitText(ch, 1)
        if (ch.first().isLetter()) {
            currentWord.append(ch.lowercase())
            updateCandidates()
            if (isShifted) {
                isShifted = false
                rebuildKeys()
            }
        } else {
            currentWord.clear()
            updateCandidates()
        }
    }

    private fun commitPunctuation(p: String) {
        currentInputConnection?.commitText(p, 1)
        currentWord.clear()
        updateCandidates()
    }

    private fun commitSpace() {
        currentInputConnection?.commitText(" ", 1)
        currentWord.clear()
        updateCandidates()
    }

    private fun commitSuggestion(word: String) {
        val ic = currentInputConnection ?: return
        if (currentWord.isNotEmpty()) {
            ic.deleteSurroundingText(currentWord.length, 0)
        }
        val finalWord = if (isShifted) word.replaceFirstChar { it.uppercase() } else word
        ic.commitText("$finalWord ", 1)
        currentWord.clear()
        isShifted = false
        rebuildKeys()
        updateCandidates()
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
        if (currentWord.isNotEmpty()) {
            currentWord.deleteCharAt(currentWord.length - 1)
        }
        updateCandidates()
    }

    private fun handleEnter() {
        val ic = currentInputConnection ?: return
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: 0
        if (action != 0 && action != EditorInfo.IME_ACTION_NONE) {
            ic.performEditorAction(action)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
        currentWord.clear()
        updateCandidates()
    }

    private fun updateCandidates() {
        val prefix = currentWord.toString()
        val matches = if (prefix.isEmpty()) {
            listOf("", "", "")
        } else {
            val found = dictionary.filter { it.startsWith(prefix) }.take(3)
            List(3) { idx -> found.getOrElse(idx) { "" } }
        }
        candViews.forEachIndexed { i, tv -> tv.text = matches[i] }
    }
}
