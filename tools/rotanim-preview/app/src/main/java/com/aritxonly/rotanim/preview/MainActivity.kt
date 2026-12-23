package com.aritxonly.rotanim.preview

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : Activity() {

    private lateinit var previewView: RotationPreviewView
    private lateinit var previewCard: FrameLayout
    private lateinit var playButton: TextView
    private lateinit var speedButton: TextView
    private lateinit var loopCheck: CheckBox
    private lateinit var dataCheck: CheckBox
    private lateinit var seekBar: SeekBar
    private lateinit var timeLabel: TextView
    private lateinit var diagText: TextView
    private val typeChips = ArrayList<Pair<Int, TextView>>()
    private val pairChips = ArrayList<Pair<Int, TextView>>()

    private var selectedType = 1 // 1..5, or -1 for the 180° animation
    private var last90Type = 1
    private var selectedPairIndex = 0
    private var progress = 0f
    private var playing = false
    private var loop = true
    private var speed = 1f
    private var holdUntilNs = 0L
    private var lastFrameNs = 0L
    private var lastInfo: PreviewFrameInfo? = null

    private val bgColor = Color.rgb(11, 14, 20)
    private val cardColor = Color.rgb(20, 25, 34)
    private val chipColor = Color.rgb(26, 33, 48)
    private val textPrimary = Color.rgb(242, 245, 250)
    private val textSecondary = Color.rgb(148, 160, 181)
    private val accent = Color.rgb(255, 213, 74)
    private val accentText = Color.rgb(22, 25, 32)

    private val pairs = listOf(
        intArrayOf(0, 1),
        intArrayOf(0, 3),
        intArrayOf(1, 0),
        intArrayOf(3, 0),
        intArrayOf(0, 2), // 180°
    )
    private val pairLabels = listOf("0 → 1", "0 → 3", "1 → 0", "3 → 0", "0 → 2 · 180°")
    private val typeDefs = listOf(
        1 to "1 topVideo",
        2 to "2 centerTopVideo",
        3 to "3 centerVideo",
        4 to "4 center",
        5 to "5 ui",
        -1 to "180° 翻转",
    )

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!playing) return
            val now = System.nanoTime()
            if (holdUntilNs != 0L) {
                if (now < holdUntilNs) {
                    previewView.postOnAnimation(this)
                    return
                }
                holdUntilNs = 0L
                progress = 0f
                lastFrameNs = now
                previewView.setProgress(progress)
                updateTransportUi()
                previewView.postOnAnimation(this)
                return
            }
            val dt = (now - lastFrameNs).coerceAtLeast(0L) / 1_000_000_000f
            lastFrameNs = now
            progress += dt * speed * 1000f / previewView.durationMs.toFloat()
            if (progress >= 1f) {
                progress = 1f
                if (loop) {
                    holdUntilNs = now + 650_000_000L
                } else {
                    playing = false
                }
            }
            previewView.setProgress(progress)
            updateTransportUi()
            if (playing) {
                previewView.postOnAnimation(this)
            } else {
                updatePlayButton()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        }
        setContentView(buildUi())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.setSystemBarsAppearance(
                0,
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
            )
        }
        applySelection(autoPlay = true)
    }

    override fun onPause() {
        super.onPause()
        pause()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun sp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)

    private fun rounded(color: Int, radiusDp: Int, strokeColor: Int? = null, strokeDp: Int = 1): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(color)
            if (strokeColor != null) setStroke(dp(strokeDp), strokeColor)
        }
    }

    private fun buildUi(): View {
        val root = FrameLayout(this).apply { setBackgroundColor(bgColor) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            root.setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                view.setPadding(0, bars.top, 0, bars.bottom)
                insets
            }
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(6))
            layoutParams = FrameLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT,
            )
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            layoutParams = FrameLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT,
            )
            addView(content, FrameLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ))
        }
        root.addView(scroll)

        // Title
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(TextView(this).apply {
            text = "HyperOS 横屏旋转动画"
            setTextColor(textPrimary)
            textSize = 21f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            includeFontPadding = false
        })
        titleRow.addView(TextView(this).apply {
            text = "  复刻预览"
            setTextColor(accentText)
            setBackground(rounded(accent, 10))
            textSize = 11f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            includeFontPadding = false
            setPadding(dp(9), dp(4), dp(9), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { leftMargin = dp(8) }
        })
        content.addView(titleRow)

        content.addView(TextView(this).apply {
            text = "Xiaomi 17 · HyperOS 4.0.8 · 白名单旋转动画逐帧复刻"
            setTextColor(textSecondary)
            textSize = 11.5f
            includeFontPadding = false
            setPadding(0, dp(4), 0, dp(7))
        })

        // Type chips (two rows so every whitelist animation stays visible without scrolling)
        val typeRowA = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(2), 0, 0)
        }
        typeDefs.take(3).forEach { (type, label) ->
            val chip = makeChip(label)
            chip.setOnClickListener { selectType(type) }
            typeChips += type to chip
            typeRowA.addView(chip)
        }
        content.addView(typeRowA)
        val typeRowB = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(4), 0, dp(2))
        }
        typeDefs.drop(3).forEach { (type, label) ->
            val chip = makeChip(label)
            chip.setOnClickListener { selectType(type) }
            typeChips += type to chip
            typeRowB.addView(chip)
        }
        content.addView(typeRowB)

        // Pair chips
        val pairRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(2), 0, dp(2))
        }
        pairs.forEachIndexed { index, _ ->
            val chip = makeChip(pairLabels[index])
            chip.setOnClickListener { selectPair(index) }
            pairChips += index to chip
            pairRow.addView(chip)
        }
        content.addView(horizontalScroll(pairRow))

        // Preview card
        previewCard = FrameLayout(this).apply {
            background = rounded(Color.rgb(14, 18, 26), 22, Color.rgb(34, 43, 58), 1)
            clipToOutline = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(260),
            ).apply {
                topMargin = dp(5)
                bottomMargin = dp(7)
            }
        }
        previewView = RotationPreviewView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT,
            )
            onFrame = { info ->
                lastInfo = info
                if (dataCheck.isChecked) {
                    diagText.text = formatInfo(info)
                }
            }
        }
        previewCard.addView(previewView)
        content.addView(previewCard)

        // Options row
        val options = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        playButton = TextView(this).apply {
            text = "暂停"
            textSize = 14f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(accentText)
            background = rounded(accent, 20)
            includeFontPadding = false
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(9), dp(20), dp(9))
            setOnClickListener { togglePlay() }
        }
        options.addView(playButton)
        speedButton = makeChip("速度 1×")
        speedButton.setOnClickListener { cycleSpeed() }
        options.addView(speedButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { leftMargin = dp(8) })
        options.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        loopCheck = makeCheckBox("循环", true)
        loopCheck.setOnCheckedChangeListener { _, checked ->
            loop = checked
            if (!checked) {
                holdUntilNs = 0L
                if (progress >= 1f) {
                    playing = false
                    previewView.removeCallbacks(frameRunnable)
                    updatePlayButton()
                }
            }
        }
        options.addView(loopCheck)
        dataCheck = makeCheckBox("数据", false)
        dataCheck.setOnCheckedChangeListener { _, checked ->
            diagText.visibility = if (checked) View.VISIBLE else View.GONE
            if (checked) {
                diagText.text = lastInfo?.let { formatInfo(it) } ?: "等待第一帧采样…"
            }
        }
        options.addView(dataCheck)
        content.addView(options)

        // Timeline
        val timelineRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(5), 0, 0)
        }
        timelineRow.addView(TextView(this).apply {
            text = "时间轴（可拖动逐帧观察）"
            setTextColor(textSecondary)
            textSize = 11f
            includeFontPadding = false
        })
        timeLabel = TextView(this).apply {
            setTextColor(textPrimary)
            textSize = 11f
            includeFontPadding = false
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        timelineRow.addView(timeLabel)
        content.addView(timelineRow)

        seekBar = SeekBar(this).apply {
            max = 1000
            progressTintList = ColorStateList.valueOf(accent)
            thumbTintList = ColorStateList.valueOf(accent)
            progressBackgroundTintList = ColorStateList.valueOf(Color.rgb(42, 51, 67))
            setPadding(0, 0, 0, 0)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    previewView.removeCallbacks(frameRunnable)
                    playing = false
                    holdUntilNs = 0L
                    this@MainActivity.progress = value / 1000f
                    previewView.setProgress(this@MainActivity.progress)
                    updateTransportUi()
                    updatePlayButton()
                }

                override fun onStartTrackingTouch(bar: SeekBar?) = Unit
                override fun onStopTrackingTouch(bar: SeekBar?) = Unit
            })
        }
        content.addView(seekBar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(28),
        ))

        diagText = TextView(this).apply {
            setTextColor(Color.rgb(185, 200, 222))
            textSize = 10.5f
            typeface = Typeface.MONOSPACE
            setBackground(rounded(Color.rgb(12, 16, 24), 12, Color.rgb(31, 40, 55), 1))
            setPadding(dp(10), dp(8), dp(10), dp(8))
            setLineSpacing(0f, 1.08f)
            includeFontPadding = false
            visibility = View.GONE
        }
        content.addView(diagText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(4) })

        content.addView(TextView(this).apply {
            text = "提取参数 · Xiaomi 17 / HyperOS 4.0.8 / Android 17\n" +
                "• 旋转弹簧 damping 0.93 / response 0.36 → 485 ms\n" +
                "• 渐隐弹簧 damping 0.95 / response 0.15 → 237 ms\n" +
                "• 180°：500 ms；前 1/3 缩至 0.94，后 2/3 回弹；前 1/2 渐隐\n" +
                "• 90°：旧截图层（TYPE_APP）在上层渐隐，新界面层（TYPE_BACKGROUND）在下层进入\n" +
                "• 5 种动画只改变裁剪锚点：顶部 16:9 / 35% 16:9 / 居中 16:9 / 中央方形 / UI\n" +
                "• 触发：应用内显示旋转，且命中 Activity 或包名白名单；手机未命中默认 center\n" +
                "• 本 APP 只还原视觉，不修改系统白名单"
            setTextColor(Color.rgb(137, 151, 173))
            textSize = 11.5f
            setLineSpacing(0f, 1.15f)
            includeFontPadding = false
            setBackground(rounded(Color.rgb(14, 18, 26), 16, Color.rgb(31, 40, 55), 1))
            setPadding(dp(14), dp(11), dp(14), dp(11))
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(8) })
        return root
    }

    private fun horizontalScroll(child: View): HorizontalScrollView {
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(child, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
            ))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
    }

    private fun makeChip(label: String): TextView {
        return TextView(this).apply {
            text = label
            textSize = 12f
            includeFontPadding = false
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(7), dp(12), dp(7))
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { rightMargin = dp(6) }
        }
    }

    private fun makeCheckBox(label: String, checked: Boolean): CheckBox {
        return CheckBox(this).apply {
            text = label
            textSize = 12f
            setTextColor(textPrimary)
            buttonTintList = ColorStateList.valueOf(accent)
            isChecked = checked
            includeFontPadding = false
            setPadding(dp(3), 0, dp(3), 0)
        }
    }

    private fun styleChip(chip: TextView, selected: Boolean) {
        chip.background = rounded(
            if (selected) accent else chipColor,
            18,
            if (selected) accent else Color.rgb(42, 52, 69),
            1,
        )
        chip.setTextColor(if (selected) accentText else textPrimary)
        chip.setTypeface(
            Typeface.DEFAULT,
            if (selected) Typeface.BOLD else Typeface.NORMAL,
        )
    }

    private fun selectType(type: Int) {
        if (type == -1) {
            selectedType = -1
            selectedPairIndex = pairs.indexOfFirst { it[0] == 0 && it[1] == 2 }
        } else {
            last90Type = type
            selectedType = type
            if (selectedPairIndex == pairs.size - 1) selectedPairIndex = 0
        }
        applySelection(autoPlay = true)
    }

    private fun selectPair(index: Int) {
        selectedPairIndex = index
        if (index == pairs.size - 1) {
            selectedType = -1
        } else if (selectedType == -1) {
            selectedType = last90Type
        }
        applySelection(autoPlay = true)
    }

    private fun currentScene(): RotationScene {
        val is180 = selectedType == -1 || selectedPairIndex == pairs.size - 1
        val pair = pairs[selectedPairIndex]
        return RotationScene(
            type = if (is180) 4 else selectedType,
            startRotation = pair[0],
            endRotation = pair[1],
            rotate180 = is180,
        )
    }

    private fun applySelection(autoPlay: Boolean) {
        val is180 = selectedType == -1 || selectedPairIndex == pairs.size - 1
        val cardHeight = dp(if (is180) 378 else 260)
        if (previewCard.layoutParams.height != cardHeight) {
            previewCard.layoutParams.height = cardHeight
            previewCard.requestLayout()
        }
        for ((type, chip) in typeChips) {
            val active = if (selectedType == -1) {
                type == -1
            } else {
                !(selectedPairIndex == pairs.size - 1) && type == selectedType
            }
            styleChip(chip, active)
        }
        for ((index, chip) in pairChips) {
            styleChip(chip, index == selectedPairIndex)
        }
        previewView.removeCallbacks(frameRunnable)
        playing = false
        holdUntilNs = 0L
        progress = 0f
        previewView.setScene(currentScene())
        previewView.setProgress(0f)
        updateTransportUi()
        updatePlayButton()
        if (autoPlay) {
            startPlayback()
        }
    }

    private fun startPlayback() {
        previewView.removeCallbacks(frameRunnable)
        playing = true
        holdUntilNs = 0L
        lastFrameNs = System.nanoTime()
        updatePlayButton()
        previewView.postOnAnimation(frameRunnable)
    }

    private fun pause() {
        if (!playing) return
        playing = false
        holdUntilNs = 0L
        previewView.removeCallbacks(frameRunnable)
        updatePlayButton()
    }

    private fun togglePlay() {
        if (playing) {
            pause()
            return
        }
        if (!loop && progress >= 1f) progress = 0f
        previewView.setProgress(progress)
        updateTransportUi()
        startPlayback()
    }

    private fun cycleSpeed() {
        speed = when (speed) {
            1f -> 0.5f
            0.5f -> 0.25f
            else -> 1f
        }
        speedButton.text = when (speed) {
            1f -> "速度 1×"
            0.5f -> "速度 0.5×"
            else -> "速度 0.25×"
        }
    }

    private fun updatePlayButton() {
        playButton.text = when {
            playing -> "暂停"
            progress >= 1f && !loop -> "重播"
            progress > 0f -> "继续"
            else -> "播放"
        }
    }

    private fun updateTransportUi() {
        val seek = (progress * 1000f).roundToInt().coerceIn(0, 1000)
        if (seekBar.progress != seek) seekBar.progress = seek
        val elapsed = (progress * previewView.durationMs).roundToInt()
        timeLabel.text = String.format(
            Locale.US, "%d / %d ms  ·  %d%%", elapsed, previewView.durationMs, (progress * 100f).roundToInt()
        )
        updatePlayButton()
    }

    private fun typeName(type: Int): String = when (type) {
        1 -> "topVideo"
        2 -> "centerTopVideo"
        3 -> "centerVideo"
        4 -> "center"
        5 -> "ui"
        else -> "?"
    }

    private fun formatInfo(info: PreviewFrameInfo): String {
        val sb = StringBuilder()
        if (info.rotate180) {
            sb.append("模式: 180° 专用翻转动画（不读白名单）   旋转: 0 → 2\n")
        } else {
            sb.append("模式: type=${info.type} (${typeName(info.type)})   旋转: ${info.startRotation} → ${info.endRotation}\n")
        }
        sb.append(
            String.format(
                Locale.US,
                "进度: %d%%   t=%d/%dms   spring=%.4f\n",
                (info.progress * 100f).roundToInt(),
                info.elapsedMs.roundToInt(),
                info.durationMs,
                info.interpolated,
            )
        )
        if (info.rotate180) {
            sb.append(
                String.format(
                    Locale.US,
                    "rotate=%.2f°   scale=%.4f   alpha=%.3f",
                    info.rotationDeg,
                    info.scaleX,
                    info.alpha,
                )
            )
        } else {
            val ex = info.exit!!
            val en = info.enter!!
            sb.append(
                String.format(
                    Locale.US,
                    "exit[APP]   rot=%.2f°  t=(%.1f, %.1f)  s=%.3f  α=%.3f\n",
                    ex.rotation, ex.tx, ex.ty, ex.scaleX, info.alpha,
                )
            )
            sb.append("exit clip=(${ex.clipLeft}, ${ex.clipTop}, ${ex.clipRight}, ${ex.clipBottom})\n")
            sb.append(
                String.format(
                    Locale.US,
                    "enter[BG]  rot=%.2f°  t=(%.1f, %.1f)  s=%.3f\n",
                    en.rotation, en.tx, en.ty, en.scaleX,
                )
            )
            sb.append("enter clip=(${en.clipLeft}, ${en.clipTop}, ${en.clipRight}, ${en.clipBottom})")
        }
        return sb.toString()
    }
}
