package dev.chainline

import android.animation.ValueAnimator
import android.app.Activity
import android.app.Dialog
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.view.inputmethod.EditorInfo
import android.text.InputType
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputFilter
import android.view.*
import android.widget.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.*

class MainActivity : Activity() {
    private companion object {
        // Survives rotation and activity recreation, resets when Android ends the process.
        var firstLaunch = true
    }

    private var intro: android.window.SplashScreenView? = null
    private val prefs by lazy { getSharedPreferences("goals", MODE_PRIVATE) }
    private val lavender = 0xffc6baff.toInt()
    private val muted = 0xffd0cce4.toInt()
    private lateinit var scroll: ScrollView
    private var shownDay = -1L
    private fun dp(n: Int) = (n * resources.displayMetrics.density).roundToInt()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.setDecorFitsSystemWindows(false)
        scroll = ScrollView(this).apply {
            isFillViewport = true
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xff413575.toInt(), 0xff141326.toInt(), 0xff142e39.toInt()))
            setOnApplyWindowInsetsListener { v, i ->
                val bars = i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                i
            }
        }
        setContentView(scroll)
        if (firstLaunch && ValueAnimator.areAnimatorsEnabled()) {
            splashScreen.setOnExitAnimationListener { splash ->
                if (!isFinishing && !isDestroyed && scroll.isShown) {
                    animateLaunch(splash)
                } else {
                    splash.remove()
                }
            }
        }
        firstLaunch = false
    }

    private fun animateLaunch(splash: android.window.SplashScreenView) {
        val icon = splash.iconView
        if (icon == null || !ValueAnimator.areAnimatorsEnabled()) {
            splash.remove()
            return
        }
        intro = splash
        val line = TextView(this).apply {
            text = "One day. One more link."
            textSize = 18f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(lavender)
            gravity = Gravity.CENTER
            setPadding(dp(16), 0, dp(16), 0)
            alpha = 0f
        }
        val lift = dp(28).toFloat()
        val center = icon.y + icon.height / 2f
        val offset = minOf(dp(76).toFloat(), splash.height * 0.18f)
        line.translationY = center - splash.height / 2f + offset + dp(12)
        splash.addView(line, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        icon.animate().translationYBy(-lift).scaleX(0.84f).scaleY(0.84f)
            .setDuration(360).setInterpolator(android.view.animation.DecelerateInterpolator()).start()
        line.animate().alpha(1f).translationYBy(-dp(12).toFloat())
            .setStartDelay(140).setDuration(300).start()
        splash.setOnClickListener { finishIntro() }
        splash.animate().alpha(0f).setStartDelay(1120).setDuration(260)
            .withEndAction { finishIntro() }.start()
    }

    private fun finishIntro() {
        val splash = intro ?: return
        intro = null
        splash.animate().cancel()
        splash.remove()
    }

    private val refresh = object : Runnable {
        override fun run() {
            if (shownDay != LocalDate.now().toEpochDay()) render()
            scroll.postDelayed(this, 1000)
        }
    }

    override fun onResume() {
        super.onResume()
        val pending = intent.getStringExtra("pendingGoal")
        intent.removeExtra("pendingGoal")
        if (pending != null && prefs.contains("goal:$pending")) select(pending)
        refresh.run()
        enableReminders()
    }

    override fun onNewIntent(incoming: android.content.Intent) {
        super.onNewIntent(incoming)
        setIntent(incoming)
    }

    private fun enableReminders() {
        if (prefs.all.keys.none { it.startsWith("goal:") }) return
        Reminders.schedule(this)
        if (android.os.Build.VERSION.SDK_INT >= 33 && !prefs.getBoolean("asked", false)) {
            prefs.edit().putBoolean("asked", true).apply()
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onPause() {
        finishIntro()
        scroll.removeCallbacks(refresh)
        super.onPause()
    }

    private fun glass(fill: Int? = null) = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(fill ?: 0x26ffffff, fill ?: 0x09ffffff)
    ).apply {
        cornerRadius = dp(26).toFloat()
        setStroke(dp(1), 0x38ffffff)
    }

    private fun column() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(18), dp(22), dp(18), dp(22))
    }

    private fun LinearLayout.label(value: String, size: Int, ink: Int = Color.WHITE,
                                   bold: Boolean = false, left: Boolean = false) =
        TextView(this@MainActivity).also {
            it.text = value
            it.textSize = size.toFloat()
            it.setTextColor(ink)
            it.gravity = if (left) Gravity.START or Gravity.CENTER_VERTICAL else Gravity.CENTER
            if (bold) it.typeface = Typeface.DEFAULT_BOLD
            it.setPadding(0, dp(4), 0, dp(4))
            addView(it, LinearLayout.LayoutParams(-1, -2))
        }

    private fun LinearLayout.space(height: Int) = addView(Space(context), 1, dp(height))

    private fun TextView.action(fill: Int?, click: () -> Unit) {
        background = RippleDrawable(ColorStateList.valueOf(0x33ffffff), glass(fill), glass(Color.WHITE))
        isFocusable = true
        minHeight = dp(54)
        setOnClickListener { click() }
    }

    private fun select(name: String) {
        prefs.edit().putString("selected", name).apply()
        render()
        scroll.scrollTo(0, 0)
    }

    private fun addGoal() = goalSheet(null)

    private fun goalSheet(remove: String?) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setCanceledOnTouchOutside(true)
        val sheet = column().apply {
            setPadding(dp(24), dp(20), dp(24), dp(24))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xf4373058.toInt(), 0xfa18182c.toInt())).apply {
                cornerRadius = dp(32).toFloat()
                setStroke(dp(1), 0x44ffffff)
            }
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        sheet.addView(header, -1, -2)
        val title = header.label(if (remove == null) "New daily goal" else "Delete goal?", 24, bold = true, left = true)
        title.isAccessibilityHeading = true
        title.layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        header.label("×", 24, muted).apply {
            contentDescription = "Close"
            action(null) { dialog.dismiss() }
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        }
        sheet.space(18)
        if (remove != null) {
            sheet.label("“$remove”", 19, bold = true, left = true)
            sheet.label("This permanently deletes this goal, its streak and all its check-ins.", 16, muted, left = true)
            sheet.space(22)
            sheet.label("Delete goal", 17, 0xff340f1c.toInt(), true).action(0xffffaab4.toInt()) {
                val next = selectionAfterRemoval(goalNames(), prefs.getString("selected", null), remove)
                prefs.edit().remove("goal:$remove").putString("selected", next).apply()
                Reminders.clear(this)
                Reminders.schedule(this)
                dialog.dismiss()
                render()
                scroll.scrollTo(0, 0)
            }
            sheet.space(10)
            sheet.label("Cancel", 16, lavender, true).action(null) { dialog.dismiss() }
        } else {
            val caption = sheet.label("Goal name", 14, lavender, true, true)
            sheet.space(5)
            val input = EditText(this).apply {
                id = View.generateViewId()
                hint = "Read for 20 minutes"
                setHintTextColor(0xffaaa5c2.toInt())
                setTextColor(Color.WHITE)
                textSize = 17f
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                isSingleLine = true
                imeOptions = EditorInfo.IME_ACTION_DONE
                filters = arrayOf(InputFilter.LengthFilter(60))
                background = glass(0x42000000).apply {
                    cornerRadius = dp(17).toFloat()
                    setStroke(dp(1), lavender)
                }
                setPadding(dp(16), dp(16), dp(16), dp(16))
            }
            caption.labelFor = input.id
            sheet.addView(input, -1, -2)
            val info = sheet.label("0 / 60", 13, muted)
            info.gravity = Gravity.END
            info.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            sheet.space(12)
            val create = sheet.label("Add goal", 17, 0xff211934.toInt(), true)
            create.action(lavender) {
                val name = input.text.toString().trim()
                prefs.edit().putStringSet("goal:$name", emptySet()).apply()
                dialog.dismiss()
                select(name)
                enableReminders()
            }
            fun validate() {
                val name = input.text.toString().trim()
                val duplicate = prefs.contains("goal:$name")
                create.isEnabled = name.isNotEmpty() && !duplicate
                create.alpha = if (create.isEnabled) 1f else 0.46f
                info.text = if (duplicate) "This goal already exists" else "${input.length()} / 60"
                info.setTextColor(if (duplicate) 0xffffb4ac.toInt() else muted)
            }
            input.addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: android.text.Editable?) = validate()
            })
            validate()
            input.setOnEditorActionListener { _, action, _ ->
                if (action != EditorInfo.IME_ACTION_DONE) false else {
                    if (create.isEnabled) create.performClick()
                    true
                }
            }
            input.requestFocus()
        }
        val panel = ScrollView(this).apply {
            setPadding(dp(12), dp(12), dp(12), dp(12))
            addView(sheet, -1, -2)
        }
        dialog.setContentView(panel)
        dialog.window!!.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setGravity(Gravity.BOTTOM)
            setDimAmount(0.55f)
            setBackgroundBlurRadius(dp(28))
            setLayout(minOf(resources.displayMetrics.widthPixels, dp(560)), -2)
            if (remove == null) setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
        }
        dialog.show()
        sheet.translationY = dp(40).toFloat()
        sheet.alpha = 0f
        sheet.animate().translationY(0f).alpha(1f).setDuration(240).start()
    }

    private fun streak(name: String) = Streak(
        prefs.getStringSet("goal:$name", emptySet())!!.map { it.toLong() }.toSet()
    )

    private fun goalNames() = prefs.all.keys.filter { it.startsWith("goal:") }.map { it.drop(5) }.sorted()

    private fun badge() = ImageView(this).apply {
        setImageResource(resources.getIdentifier("badge", "drawable", packageName))
    }

    private fun LinearLayout.appInfo() {
        space(12)
        val version = packageManager.getPackageInfo(packageName, 0).versionName
        val row = LinearLayout(this@MainActivity).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            background = RippleDrawable(ColorStateList.valueOf(0x33ffffff), glass(), glass(Color.WHITE))
            isFocusable = true
            contentDescription = "About Chainline $version. Created by @jpm5109. Open GitHub profile"
            setOnClickListener {
                val url = android.net.Uri.parse("https://github.com/jpm5109")
                try {
                    startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, url))
                } catch (_: android.content.ActivityNotFoundException) {
                    Toast.makeText(context, url.toString(), Toast.LENGTH_LONG).show()
                }
            }
        }
        addView(row, -1, -2)
        row.addView(badge(), dp(38), dp(38))
        row.addView(Space(context), dp(12), 1)
        val details = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        row.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
        details.label("About Chainline  ·  v$version", 14, bold = true, left = true)
        details.label("Created by @jpm5109", 13, lavender, left = true)
        row.label("↗", 19, lavender).layoutParams = LinearLayout.LayoutParams(dp(28), -2)
    }

    private fun render(celebrate: Boolean = false) {
        val date = LocalDate.now()
        val today = date.toEpochDay()
        shownDay = today
        val goals = goalNames()
        val name = prefs.getString("selected", null) ?: goals.firstOrNull()
        scroll.removeAllViews()
        val page = column()
        scroll.addView(page)
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        page.addView(header, -1, -2)
        header.addView(badge(), dp(38), dp(38))
        header.addView(Space(this), dp(7), 1)
        header.label("Chainline", 24, bold = true, left = true).layoutParams =
            LinearLayout.LayoutParams(0, -2, 1f)
        if (goals.isNotEmpty()) {
            header.label("＋ Add goal", 15, lavender, true).apply {
                action(null, ::addGoal)
                setPadding(dp(16), 0, dp(16), 0)
                layoutParams = LinearLayout.LayoutParams(-2, dp(48))
            }
        }
        page.label(date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")), 15, muted, left = true)
        page.space(22)
        val card = column().apply { background = glass() }
        page.addView(card, -1, -2)
        val fire = Flame()
        if (name == null) {
            card.space(24)
            card.addView(badge(), dp(132), dp(132))
            card.label("Start your streak", 27, bold = true)
            card.label("Choose one thing to do every day.\nCheck in when you finish.", 16, muted)
            card.space(26)
            card.label("＋  Add your first goal", 17, Color.BLACK, true).action(lavender, ::addGoal)
            page.appInfo()
            return
        }
        val history = streak(name)
        val count = history.current(today)
        val done = today in history.days
        card.label(name, 22, bold = true)
        val stats = LinearLayout(this).apply { gravity = Gravity.CENTER }
        card.addView(stats, -1, -2)
        stats.addView(fire, dp(112), dp(108))
        val counter = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        stats.addView(counter, -2, -2)
        val number = counter.label(count.toString(), 48, bold = true)
        counter.label("DAY STREAK", 12, lavender, true).letterSpacing = 0.12f
        card.space(18)
        val rank = Rank.at(count)
        val tint = rank.tint.toInt()
        val promoted = celebrate && count == rank.day && count > 0
        val badge = card.label(if (promoted) "★  Rank up!  $rank  ★" else "◆  $rank  ◆", 18, tint, true)
        if (promoted) {
            badge.scaleX = 0.5f
            badge.scaleY = 0.5f
            badge.animate().scaleX(1f).scaleY(1f).setDuration(650)
                .setInterpolator(android.view.animation.OvershootInterpolator()).start()
        }
        val next = rank.next
        if (next != null) {
            val track = FrameLayout(this).apply {
                background = glass(0x22ffffff)
                clipToOutline = true
            }
            val fill = View(this).apply { background = glass(tint) }
            track.addView(fill, 0, -1)
            track.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                val width = track.width * (count - rank.day) / (next.day - rank.day)
                if (fill.layoutParams.width != width) {
                    fill.layoutParams = fill.layoutParams.apply { this.width = width }
                }
            }
            card.space(6)
            card.addView(track, -1, dp(7))
            card.space(4)
            val left = next.day - count
            card.label("$left ${if (left == 1) "day" else "days"} to $next  ·  $count / ${next.day}", 14, muted)
        } else card.label("Highest rank reached", 14, muted)
        card.space(12)
        val week = LinearLayout(this)
        card.addView(week, -1, -2)
        for (offset in 6 downTo 0) {
            val day = date.minusDays(offset.toLong())
            val checked = day.toEpochDay() in history.days
            val cell = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            week.addView(cell, LinearLayout.LayoutParams(0, -2, 1f))
            cell.label(day.format(DateTimeFormatter.ofPattern("EEEEE")), 12, muted)
            val mark = cell.label(if (checked) "✓" else day.dayOfMonth.toString(),
                14, if (checked) Color.BLACK else Color.WHITE, true)
            mark.contentDescription = "$day " + if (checked) "completed" else "open"
            if (checked || offset == 0) mark.background = glass(if (checked) lavender else null)
        }
        card.space(22)
        val button = card.label(if (done) "✓  Done for today" else "✓  Check in for today",
            17, Color.BLACK, true)
        button.action(if (done) 0xff8de6ce.toInt() else lavender) {
            val now = LocalDate.now().toEpochDay()
            val updated = streak(name).complete(now)
            prefs.edit().putStringSet("goal:$name", updated.days.map { it.toString() }.toSet()).apply()
            button.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            Reminders.clear(this)
            render(true)
        }
        button.isClickable = !done
        if (celebrate) {
            fire.burst()
            number.scaleX = 0.6f
            number.scaleY = 0.6f
            number.animate().scaleX(1f).scaleY(1f).setDuration(550)
                .setInterpolator(android.view.animation.OvershootInterpolator()).start()
            number.announceForAccessibility("$count day streak, $rank rank")
        }
        page.space(22)
        val completed = goals.count { today in streak(it).days }
        val heading = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        page.addView(heading, -1, -2)
        heading.label("Daily goals", 20, bold = true, left = true).layoutParams =
            LinearLayout.LayoutParams(0, -2, 1f)
        heading.label("$completed of ${goals.size} done", 14, lavender, true).layoutParams =
            LinearLayout.LayoutParams(-2, -2)
        for (goal in goals) {
            page.space(10)
            val record = streak(goal)
            val days = record.current(today)
            val rankOfGoal = Rank.at(days)
            val checked = today in record.days
            val row = LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                background = glass(if (goal == name) 0x404f49cc else null).apply {
                    if (goal == name) setStroke(dp(1), lavender)
                }
                setPadding(dp(8), dp(8), dp(6), dp(8))
            }
            page.addView(row, -1, -2)
            val pick = LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                isFocusable = true
                contentDescription = "$goal, $days days, $rankOfGoal, " + if (checked) "done" else "pending"
                setOnClickListener { select(goal) }
            }
            row.addView(pick, LinearLayout.LayoutParams(0, -2, 1f))
            pick.label(if (checked) "✓" else "○", 22, if (checked) 0xff8de6ce.toInt() else muted)
                .layoutParams = LinearLayout.LayoutParams(dp(40), -2)
            val details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            pick.addView(details, -1, -2)
            details.label(goal, 16, bold = true, left = true)
            details.label("$rankOfGoal  ·  $days ${if (days == 1) "day" else "days"}", 13,
                rankOfGoal.tint.toInt(), left = true)
            val trash = ImageButton(this).apply {
                setImageResource(resources.getIdentifier("trash", "drawable", packageName))
                contentDescription = "Delete $goal"
                background = RippleDrawable(ColorStateList.valueOf(0x33ffffff), null, glass(Color.WHITE))
                setOnClickListener { goalSheet(goal) }
            }
            row.addView(trash, dp(48), dp(48))
        }
        page.space(18)
        page.label("Daily reminders  ·  8 AM, 2 PM, 8 PM", 14, muted).apply {
            minHeight = dp(48)
            setOnClickListener {
                startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName))
            }
        }
        page.appInfo()
    }

    private inner class Flame : View(this@MainActivity) {
        private val icon = getDrawable(resources.getIdentifier("flame", "drawable", packageName))!!
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var phase = 1f

        fun burst() {
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 1050
                addUpdateListener {
                    phase = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

        override fun onDraw(canvas: Canvas) {
            val r = height / 2f
            canvas.translate(width / 2f, r)
            paint.shader = RadialGradient(0f, 0f, r, 0x88ff7743.toInt(), 0x00ff7743, Shader.TileMode.CLAMP)
            canvas.drawCircle(0f, 0f, r, paint)
            paint.shader = null
            if (phase < 1f) for (i in 0..17) {
                val angle = i * PI / 9
                val distance = r * (0.35 + phase * (0.6 + i % 3 * 0.12))
                paint.color = if (i % 2 == 0) lavender else 0xffffcd67.toInt()
                paint.alpha = ((1 - phase) * 255).toInt()
                canvas.drawCircle((cos(angle) * distance).toFloat(),
                    (sin(angle) * distance).toFloat(), dp(3).toFloat(), paint)
            }
            paint.alpha = 255
            val size = (r * (0.74 + sin(phase * PI * 3) * (1 - phase) * 0.31)).toInt()
            icon.setBounds(-size, -size, size, size)
            icon.draw(canvas)
        }
    }
}
