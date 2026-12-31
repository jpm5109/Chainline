package dev.chainline

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.text.InputFilter
import android.text.InputType
import android.view.*
import android.widget.*
import java.io.ByteArrayOutputStream
import java.util.Base64
import kotlin.math.roundToInt

class AccountPanel(private val host: Activity, private val vault: Vault, private val refresh: () -> Unit) {
    private val accent = 0xffcebcff.toInt()
    private val mint = 0xff99eddb.toInt()
    private val dim = 0xffc5c1db.toInt()
    private val avatars = listOf("🦊","🐲","🐼","🦉","🚀","👾","🦁","🐺")
    private var photo = ""
    private var avatar = ""
    private var name = ""
    private var bio = ""
    private var pendingFile: ByteArray? = null
    private var busy = false
    private val dialog = FloatingMenu(host) { menu() }
    private lateinit var page: LinearLayout
    private fun dp(v: Int) = (host.resources.displayMetrics.density * v).roundToInt()
    private fun surface(color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(17).toFloat()
        setStroke(dp(1), 0x23ffffff)
    }
    private fun note(value: String) = Toast.makeText(host, value, Toast.LENGTH_LONG).show()

    private fun title(value: String, main: Boolean = false) {
        page = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(18), dp(20), dp(32))
        }
        dialog.display(value, main, page)
    }

    private fun text(value: String, size: Int = 15, color: Int = dim, strong: Boolean = false) =
        TextView(host).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            if (strong) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(7), 0, dp(7))
            page.addView(this, -1, -2)
        }

    private fun button(value: String, primary: Boolean = false, action: () -> Unit) {
        text(value, 16, if (primary) 0xff211734.toInt() else Color.WHITE, true).apply {
            minHeight = dp(54)
            gravity = Gravity.CENTER
            background = surface(if (primary) accent else 0x16ffffff)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
            isFocusable = true
            setOnClickListener { if (!busy && !dialog.closing) action() }
        }
    }

    private fun field(label: String, value: String = "", limit: Int = 128, secret: Boolean = false): EditText {
        val caption = text(label, 14, accent, true)
        return EditText(host).apply {
            id = View.generateViewId()
            caption.labelFor = id
            background = surface(0x39000000)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            minHeight = dp(50)
            setTextColor(Color.WHITE)
            setSingleLine(true)
            if (secret) {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
            textSize = 16f
            filters = arrayOf(InputFilter.LengthFilter(limit))
            setText(value)
            page.addView(this, -1, -2)
        }
    }

    private fun <T> work(message: String, task: () -> T, done: (T) -> Unit) {
        if (busy) return
        busy = true
        title(message)
        page.addView(ProgressBar(host), dp(44), dp(44))
        val screen = page
        Thread {
            val result = runCatching(task)
            host.runOnUiThread {
                busy = false
                if (host.isDestroyed || host.isFinishing) return@runOnUiThread
                if (!dialog.isShowing || dialog.closing || page !== screen) {
                    note(if (result.isSuccess) "Task finished. Reopen the menu to continue." else "Task failed.")
                    return@runOnUiThread
                }
                result.fold(done) { error ->
                    menu()
                    note(when (error) {
                        is java.security.GeneralSecurityException -> "Wrong passphrase or damaged backup."
                        is java.io.IOException -> "Could not access the file. Check access and try again."
                        else -> "Unable to complete this action. Check the file or configuration."
                    })
                }
            }
        }.start()
    }

    private fun portrait(encoded: String, emoji: String) {
        val bitmap = runCatching {
            val bytes = Base64.getDecoder().decode(encoded)
            val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, size)
            require(size.outWidth in 1..512 && size.outHeight in 1..512)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
        val view = if (bitmap == null) TextView(host).apply {
            textSize = 38f
            gravity = Gravity.CENTER
            text = emoji.takeIf { it in avatars } ?: avatars.first()
        } else ImageView(host).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageBitmap(bitmap)
        }
        view.background = surface(0x26ffffff).apply { shape = GradientDrawable.OVAL }
        view.clipToOutline = true
        page.addView(view, dp(80), dp(80))
    }

    fun menu() {
        title("My Chainline", true)
        portrait(vault.text("photo"), vault.text("avatar"))
        text(vault.text("name").ifBlank { "Streak keeper" }, 21, Color.WHITE, true).gravity = Gravity.CENTER
        if (vault.text("bio").isNotBlank()) text(vault.text("bio")).gravity = Gravity.CENTER
        val count = vault.keys.count { it.startsWith("goal:") }
        val best = vault.keys.filter { it.startsWith("goal:") }.maxOfOrNull { k ->
            Streak(vault.days(k).map(String::toLong).toSet()).current(java.time.LocalDate.now().toEpochDay())
        } ?: 0
        text("$count goals   ·   ${Rank.at(best)}   ·   $best day best active streak", 14, mint).gravity = Gravity.CENTER
        button("Edit profile", true) {
            name = vault.text("name")
            bio = vault.text("bio")
            photo = vault.text("photo")
            avatar = vault.text("avatar").ifBlank { avatars.first() }
            profile()
        }
        button("Reminders") { reminderSettings() }
        text("YOUR DATA", 12, accent, true)
        button("Encrypted backup & restore") { backups() }
        text("Save a backup before uninstalling. Changes stay on this phone until you back up.", 14)
        text("SUPPORT", 12, accent, true)
        button("Feedback & bug reports") {
            title("Feedback")
            text("Open a draft on GitHub. You review and submit it there. Issues are public. Leave out names, goal details and passwords.")
            button("Report a bug  ↗", true) { issue("Bug", "What happened?\n\nSteps to reproduce\n\nExpected result\n\nAndroid and app version") }
            button("Suggest a feature  ↗") { issue("Idea", "What would you like to do?\n\nHow would it help?") }
            button("Security reporting  ↗") { link("https://github.com/jpm5109/Chainline/security/policy") }
        }
        button("About Chainline") {
            title("Chainline")
            page.addView(ImageView(host).apply { setImageResource(host.applicationInfo.icon) }, dp(84), dp(84))
            val version = host.packageManager.getPackageInfo(host.packageName, 0).versionName
            text("Version $version  ·  Created by @jpm5109", 16, mint)
            text("One day. One more link.\nTrack goals offline and protect your history with encrypted backups.")
            button("Creator on GitHub  ↗", true) { link("https://github.com/jpm5109") }
            button("Project & releases  ↗") { link("https://github.com/jpm5109/Chainline") }
        }
    }

    fun reminderSettings() {
        title("Reminders")
        text("Daily schedule", 21, Color.WHITE, true)
        text("Choose three local times. Reminders stop when you finish all your goals for the day.")
        val times = Reminders.times(vault).toMutableList()
        val labels = listOf("First", "Second", "Third")
        val rows = mutableListOf<TextView>()
        fun updateRows() {
            rows.forEachIndexed { index, row ->
                val time = Reminders.format(host, times[index])
                row.text = "${labels[index]}     ·     $time"
                row.contentDescription = "Change ${labels[index].lowercase()} reminder, $time"
            }
        }
        times.indices.forEach { index ->
            val row = text("", 18, Color.WHITE, true).apply {
                minHeight = dp(60)
                gravity = Gravity.CENTER
                isFocusable = true
                background = surface(0x16ffffff)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
                setOnClickListener {
                    val current = times[index]
                    TimePickerDialog(host, { _, hour, minute ->
                        val selected = hour * 60 + minute
                        if (selected != current && selected in times) {
                            note("Choose a different time for each reminder.")
                        } else {
                            times[index] = selected
                            times.sort()
                            updateRows()
                        }
                    }, current / 60, current % 60, android.text.format.DateFormat.is24HourFormat(host)).show()
                }
            }
            rows.add(row)
        }
        updateRows()
        text("Tap a time to change it. Android may deliver reminders a little later.", 14)
        button("Save schedule", true) {
            Reminders.save(host, times)
            refresh()
            menu()
            note("Reminder times saved")
        }
        button("Reset to defaults") {
            times.clear()
            times.addAll(Schedule.defaults)
            updateRows()
        }
    }

    private fun issue(kind: String, body: String) =
        link("https://github.com/jpm5109/Chainline/issues/new?title=" + Uri.encode("[$kind] ") + "&body=" + Uri.encode(body))

    private fun link(url: String) {
        try { host.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: android.content.ActivityNotFoundException) { note("Install a browser to open this link.") }
    }

    private fun profile() {
        title("Edit profile")
        portrait(photo, avatar)
        val n = field("Display name", name, 40)
        val b = field("About me", bio, 160)
        fun capture() { name = n.text.toString().trim(); bio = b.text.toString().trim() }
        text("Choose an avatar", 14, accent, true)
        avatars.chunked(4).forEach { items ->
            val row = LinearLayout(host)
            page.addView(row, -1, -2)
            items.forEach { symbol ->
                val choice = TextView(host).apply {
                    text = symbol
                    textSize = 26f
                    gravity = Gravity.CENTER
                    if (avatar == symbol && photo.isEmpty()) background = surface(0x55c6baff)
                    setOnClickListener { capture(); avatar = symbol; photo = ""; profile() }
                }
                row.addView(choice, LinearLayout.LayoutParams(0, dp(54), 1f))
            }
        }
        button("Choose a photo") {
            capture()
            pick(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*"), 71)
        }
        button("Save profile", true) {
            capture()
            vault.edit().putString("name", name).putString("bio", bio)
                .putString("avatar", avatar).putString("photo", photo).apply()
            menu()
        }
    }

    private fun pick(intent: Intent, code: Int) {
        try { host.startActivityForResult(intent.addCategory(Intent.CATEGORY_OPENABLE), code) }
        catch (_: android.content.ActivityNotFoundException) { note("No file picker available.") }
    }

    fun result(request: Int, uri: Uri?) {
        if (uri == null) { pendingFile = null; return }
        when (request) {
            71 -> work("Preparing photo", {
                val src = ImageDecoder.createSource(host.contentResolver, uri)
                val bitmap = ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    require(!info.isAnimated)
                    val scale = maxOf(info.size.width, info.size.height) / 320f
                    if (scale > 1) decoder.setTargetSize(maxOf(1,(info.size.width/scale).toInt()), maxOf(1,(info.size.height/scale).toInt()))
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
                val out = ByteArrayOutputStream()
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out))
                Base64.getEncoder().encodeToString(out.toByteArray())
            }) { photo = it; profile() }
            72 -> {
                val data = pendingFile ?: return note("Please export again.")
                pendingFile = null
                work("Saving backup", {
                    checkNotNull(host.contentResolver.openOutputStream(uri, "wt")).use { it.write(data) }
                    checkNotNull(host.contentResolver.openInputStream(uri)).use { check(it.bounded(Backup.LIMIT).contentEquals(data)) }
                }) { backups(); note("Backup saved and verified. Keep the file and passphrase.") }
            }
            73 -> work("Reading backup", {
                checkNotNull(host.contentResolver.openInputStream(uri)).use { it.bounded(Backup.LIMIT) }
            }) { unlock(it) }
        }
    }

    private fun backups() {
        title("Encrypted backups")
        text("Save your goals, check-ins and profile outside Chainline. Choose Documents on your phone before uninstalling. After reinstalling, restore the file with your passphrase.")
        button("Create backup file", true) { protect { data ->
            pendingFile = data
            backups()
            pick(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream")
                .putExtra(Intent.EXTRA_TITLE, "Chainline-${java.time.LocalDate.now()}.chainline"), 72)
        } }
        button("Restore from file") { pick(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"), 73) }
        text("Manual backups only. Make a fresh copy after changes. If you lose the passphrase, the backup cannot be recovered.")
    }

    private fun protect(next: (ByteArray) -> Unit) {
        title("Protect your backup")
        text("Use a unique passphrase of at least 12 characters. Keep it in your password manager. It never leaves this device.")
        val pass = field("Backup passphrase", secret = true)
        val confirm = field("Confirm passphrase", secret = true)
        button("Encrypt backup", true) {
            if (pass.length() < 12 || pass.text.isBlank() || pass.text.toString() != confirm.text.toString()) {
                note("Use at least 12 characters and match both fields.")
                return@button
            }
            val chars = pass.text.toString().toCharArray()
            val data = vault.snapshot()
            work("Encrypting", { try { Backup.export(chars, data) } finally { chars.fill(' '); data.fill(0) } }, next)
        }
    }

    private fun unlock(file: ByteArray) {
        title("Unlock backup")
        val pass = field("Backup passphrase", secret = true)
        button("Review backup", true) {
            val chars = pass.text.toString().toCharArray()
            work("Verifying backup", {
                try { vault.validate(Backup.restore(chars, file)) } finally { chars.fill(' ') }
            }) { doc ->
                title("Restore backup?")
                val count = doc.keys().asSequence().count { it.startsWith("goal:") }
                text("Replace the profile and all goals on this device with $count saved goals? Changes since that backup will be lost.")
                button("Replace local data", true) {
                    vault.replace(doc)
                    Reminders.clear(host)
                    Reminders.schedule(host)
                    dialog.hideMenu()
                    refresh()
                    note("Backup restored")
                }
                button("Cancel") { menu() }
            }
        }
    }

    fun close() { dialog.dismiss() }
}
