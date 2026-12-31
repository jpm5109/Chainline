package dev.chainline

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.*
import android.view.*
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.*
import kotlin.math.roundToInt

internal class FloatingMenu(private val host: Activity, private val home: () -> Unit) :
    Dialog(host, android.R.style.Theme_Material_NoActionBar) {
    private fun dp(value: Int) = (value * host.resources.displayMetrics.density).roundToInt()
    private val shade = View(host)
    private val panel = FrameLayout(host)
    private var atHome = true
    var closing = false
        private set

    init {
        window!!.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setWindowAnimations(0)
            setDecorFitsSystemWindows(false)
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            addFlags(WindowManager.LayoutParams.FLAG_SECURE or WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            attributes = attributes.apply { blurBehindRadius = dp(12) }
        }
        shade.setBackgroundColor(0x88080618.toInt())
        shade.setOnClickListener { hideMenu() }
        shade.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        panel.apply {
            isClickable = true
            elevation = dp(12).toFloat()
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xe638305b.toInt(), 0xed19182e.toInt(), 0xe5203342.toInt())).apply {
                cornerRadius = dp(30).toFloat()
                setStroke(dp(1), 0x40ffffff)
            }
            clipToOutline = true
        }
        val root = FrameLayout(host)
        root.addView(shade, -1, -1)
        root.addView(panel, FrameLayout.LayoutParams(-1, -1, Gravity.START))
        root.setOnApplyWindowInsetsListener { _, insets ->
            val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
            val width = host.windowManager.currentWindowMetrics.bounds.width() - safe.left - safe.right
            val params = panel.layoutParams as FrameLayout.LayoutParams
            params.width = minOf(dp(392), (width * .86f).roundToInt())
            params.setMargins(safe.left + dp(12), safe.top + dp(12), safe.right + dp(12), safe.bottom + dp(12))
            panel.layoutParams = params
            insets
        }
        setContentView(root)
        window!!.setLayout(-1, -1)
    }

    override fun cancel() {
        if (!closing) {
            if (atHome) hideMenu() else home()
        }
    }

    fun hideMenu() {
        if (!isShowing || closing) return
        closing = true
        window!!.insetsController?.hide(WindowInsets.Type.ime())
        shade.animate().alpha(0f).setDuration(200).start()
        panel.animate().translationX(-panel.width.toFloat() - dp(20)).alpha(0f)
            .setInterpolator(AccelerateInterpolator()).setDuration(210)
            .withEndAction { dismiss() }.start()
    }

    override fun dismiss() {
        panel.animate().cancel()
        shade.animate().cancel()
        panel.removeAllViews()
        super.dismiss()
        closing = false
    }

    fun display(title: String, main: Boolean, page: View) {
        if (closing) return
        atHome = main
        val header = LinearLayout(host).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(6))
        }
        if (!main) header.addView(control(false), dp(48), dp(48))
        header.addView(TextView(host).apply {
            text = title
            isAccessibilityHeading = true
            setTextColor(Color.WHITE)
            textSize = if (main) 23f else 19f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), 0, dp(6), 0)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(control(true), dp(50), dp(50))
        val screen = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
            addView(header, -1, -2)
            addView(ScrollView(host).apply { addView(page, -1, -2) }, -1, -1)
        }
        panel.removeAllViews()
        panel.addView(screen, -1, -1)
        if (isShowing) {
            window!!.insetsController?.hide(WindowInsets.Type.ime())
            screen.translationX = dp(if (main) -16 else 16).toFloat()
            screen.alpha = 0.35f
            screen.animate().alpha(1f).translationX(0f).setDuration(185)
                .setInterpolator(DecelerateInterpolator()).start()
        } else {
            panel.translationX = -minOf(dp(420), host.windowManager.currentWindowMetrics.bounds.width()).toFloat()
            panel.alpha = 0.3f
            shade.alpha = 0f
            show()
            shade.animate().alpha(1f).setDuration(260).start()
            panel.animate().translationX(0f).alpha(1f).setDuration(300)
                .setInterpolator(DecelerateInterpolator(1.6f)).start()
        }
    }

    private fun control(close: Boolean) = object : ImageButton(host) {
        private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = dp(3).toFloat()
        }
        init {
            contentDescription = if (close) "Close menu" else "Back to menu"
            background = RippleDrawable(ColorStateList.valueOf(0x45ffffff), GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (close) 0x31ffffff else 0x13ffffff)
                setStroke(dp(1), 0x44ffffff)
            }, null)
            setOnClickListener { if (!closing) { if (close) hideMenu() else home() } }
        }
        override fun onDraw(canvas: Canvas) {
            val r = dp(9).toFloat()
            canvas.translate(width / 2f, height / 2f)
            if (close) {
                canvas.drawLine(-r, -r, r, r, ink)
                canvas.drawLine(-r, r, r, -r, ink)
            } else {
                canvas.drawLine(-r/2, 0f, r/2, r, ink)
                canvas.drawLine(-r/2, 0f, r/2, -r, ink)
            }
        }
    }
}
