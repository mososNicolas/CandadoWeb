package com.personal.candadoweb.presentation

import android.app.Activity
import android.app.AlertDialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.personal.candadoweb.R
import com.personal.candadoweb.data.PasswordStore
import com.personal.candadoweb.data.PrefsBlockRepository
import com.personal.candadoweb.domain.AddBlockedUrlUseCase
import com.personal.candadoweb.domain.GenerateMathChallengeUseCase
import com.personal.candadoweb.domain.VerifyChallengeUseCase
import com.personal.candadoweb.service.AppBlockerAccessibilityService
import com.personal.candadoweb.service.AppDeviceAdminReceiver
import com.personal.candadoweb.service.GraceWindow

private const val TEXT = "#E0E0E0"
private const val MUTED = "#9E9E9E"
private const val OUTLINE = "#424242"
private const val WARNING = "#CF6679"
private const val DARK = "#121212"

class MainActivity : Activity() {
    private class Permission(val name: Int, val granted: Boolean, val intent: Intent)

    private val repo by lazy { PrefsBlockRepository(this) }
    private val password by lazy { PasswordStore(this) }
    private val admin by lazy { ComponentName(this, AppDeviceAdminReceiver::class.java) }
    private lateinit var root: LinearLayout
    private lateinit var input: EditText
    private var listVisible = false
    private var permissionsExpanded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = column().apply { setPadding(dp(24), dp(16), dp(24), dp(32)) }
        input = field(R.string.input_hint, InputType.TYPE_TEXT_VARIATION_URI)
        setContentView(ScrollView(this).apply { fitsSystemWindows = true; addView(root) })
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onStop() {
        super.onStop()
        listVisible = false
        permissionsExpanded = false
    }

    private fun render() {
        root.removeAllViews()
        root.addView(label(getString(R.string.app_name), 24f, TEXT, true))
        val permissions = permissions()
        val active = permissions.count { it.granted }
        // Configurada: bloquear es lo principal. Incompleta: primero los permisos.
        if (active == permissions.size) {
            addBlockSection()
            addArmedStatus(permissions)
        } else {
            section(getString(R.string.status_incomplete, active, permissions.size))
            addPermissions(permissions)
            addBlockSection()
        }
        addListSection()
        section(getString(R.string.section_settings))
        root.addView(button(R.string.unlock) { showChallenge() })
    }

    private fun permissions(): List<Permission> {
        val dpm = getSystemService(DevicePolicyManager::class.java)
        return listOf(
            Permission(R.string.perm_admin, dpm.isAdminActive(admin),
                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)),
            Permission(R.string.perm_accessibility, accessibilityEnabled(),
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)),
            Permission(R.string.perm_overlay, Settings.canDrawOverlays(this),
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, ownUri()))
        )
    }

    private fun addPermissions(permissions: List<Permission>) {
        permissions.forEach { p ->
            val template = if (p.granted) R.string.perm_granted else R.string.perm_missing
            root.addView(button(getString(template, getString(p.name)), if (p.granted) OUTLINE else WARNING) {
                startActivity(p.intent)
            })
        }
        root.addView(label(getString(R.string.restricted_hint), 13f, MUTED))
        root.addView(button(R.string.app_info) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, ownUri()))
        })
    }

    private fun addArmedStatus(permissions: List<Permission>) {
        root.addView(label(getString(R.string.status_armed), 13f, MUTED), spaced(24))
        root.addView(label(getString(if (permissionsExpanded) R.string.collapse else R.string.review), 13f, TEXT).apply {
            paint.isUnderlineText = true
            setPadding(0, dp(8), 0, dp(8))
            setOnClickListener { permissionsExpanded = !permissionsExpanded; render() }
        })
        if (permissionsExpanded) addPermissions(permissions)
    }

    private fun addBlockSection() {
        section(getString(R.string.section_block))
        root.addView(input, spaced())
        root.addView(button(R.string.block_forever, primary = true) { confirmAdd() })
    }

    private fun addListSection() {
        section(getString(R.string.section_list))
        val content = if (!listVisible) getString(R.string.list_protected)
            else repo.getAll().map { it.pattern }.sorted().joinToString("\n")
                .ifEmpty { getString(R.string.list_empty) }
        root.addView(label(content, 15f, MUTED).apply { typeface = Typeface.MONOSPACE })
        root.addView(button(if (listVisible) R.string.hide_list else R.string.show_list) { toggleList() })
        root.addView(button(R.string.change_password) { changePassword() })
    }

    private fun accessibilityEnabled(): Boolean {
        val mine = ComponentName(this, AppBlockerAccessibilityService::class.java)
        return Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            .orEmpty().split(':').any { ComponentName.unflattenFromString(it) == mine }
    }

    private fun confirmAdd() {
        val value = input.text.toString()
        dialog(getString(R.string.confirm_title, value), R.string.block_forever) {
            if (AddBlockedUrlUseCase(repo)(value)) {
                input.text.clear()
                render()
            } else toast(R.string.invalid_pattern)
        }.setMessage(R.string.confirm_message).show()
    }

    private fun showChallenge() {
        val c = GenerateMathChallengeUseCase()()
        val answer = field(R.string.challenge_title, 0).apply { inputType = InputType.TYPE_CLASS_NUMBER }
        dialog(getString(R.string.challenge_title), R.string.accept) {
            if (VerifyChallengeUseCase()(c, answer.text.toString())) {
                GraceWindow.open()
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } else toast(R.string.wrong_answer)
        }.setMessage(getString(R.string.challenge_body, c.equations.joinToString("\n"), c.a, c.b, c.modulus))
            .setView(answer).setCancelable(false).show()
    }

    private fun toggleList() {
        fun show() { listVisible = true; render() }
        when {
            listVisible -> { listVisible = false; render() }
            !password.exists() -> passwordDialog(R.string.pw_create, R.string.pw, R.string.pw_repeat) {
                if (it[0].length >= 4 && it[0] == it[1]) { password.save(it[0]); show() }
                else toast(R.string.pw_rule)
            }
            else -> passwordDialog(R.string.show_list, R.string.pw) {
                if (password.matches(it[0])) show() else toast(R.string.pw_wrong)
            }
        }
    }

    private fun changePassword() {
        if (!password.exists()) return toast(R.string.pw_create_first)
        passwordDialog(R.string.change_password, R.string.pw_current, R.string.pw_new, R.string.pw_repeat) {
            when {
                !password.matches(it[0]) -> toast(R.string.pw_wrong)
                it[1].length < 4 || it[1] != it[2] -> toast(R.string.pw_rule)
                else -> { password.save(it[1]); toast(R.string.pw_changed) }
            }
        }
    }

    private fun passwordDialog(title: Int, vararg hints: Int, onOk: (List<String>) -> Unit) {
        val fields = hints.map { field(it, InputType.TYPE_TEXT_VARIATION_PASSWORD) }
        val body = column().apply {
            setPadding(dp(20), 0, dp(20), 0)
            fields.forEach(::addView)
        }
        dialog(getString(title), R.string.accept) { onOk(fields.map { it.text.toString() }) }
            .setView(body).show()
    }

    private fun dialog(title: String, positive: Int, onOk: () -> Unit) = AlertDialog.Builder(this)
        .setTitle(title)
        .setPositiveButton(positive) { _, _ -> onOk() }
        .setNegativeButton(R.string.cancel, null)

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun field(hintRes: Int, variation: Int) = EditText(this).apply {
        setHint(hintRes)
        inputType = InputType.TYPE_CLASS_TEXT or variation
    }

    private fun label(value: String, size: Float, color: String, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(Color.parseColor(color))
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun section(title: String) = root.addView(label(title, 15f, TEXT, true), spaced(28))

    private fun button(res: Int, primary: Boolean = false, action: () -> Unit) =
        button(getString(res), OUTLINE, primary, action)

    private fun button(value: String, stroke: String, primary: Boolean = false, action: () -> Unit) =
        Button(this).apply {
            text = value
            isAllCaps = false
            setTextColor(Color.parseColor(if (primary) DARK else TEXT))
            minHeight = dp(52)
            stateListAnimator = null
            val shape = GradientDrawable().apply {
                cornerRadius = dp(6).toFloat()
                setColor(Color.parseColor(if (primary) TEXT else DARK))
                setStroke(dp(1), Color.parseColor(if (primary) TEXT else stroke))
            }
            background = RippleDrawable(ColorStateList.valueOf(Color.parseColor("#559E9E9E")), shape, null)
            layoutParams = spaced()
            setOnClickListener { action() }
        }

    private fun spaced(top: Int = 12) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun ownUri() = Uri.parse("package:$packageName")
    private fun toast(res: Int): Unit = Toast.makeText(this, res, Toast.LENGTH_LONG).show()
}
