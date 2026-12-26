package com.personal.candadoweb.service

import android.accessibilityservice.AccessibilityService
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.personal.candadoweb.R
import com.personal.candadoweb.data.PrefsBlockRepository
import com.personal.candadoweb.domain.CheckUrlBlockedUseCase
import com.personal.candadoweb.presentation.BlockScreenActivity

class AppBlockerAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val recheck = Runnable { inspect() }
    private val isBlocked by lazy { CheckUrlBlockedUseCase(PrefsBlockRepository(this)) }
    private val browserCache = HashMap<String, Boolean>()
    private var lastBlock = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent) = inspect()

    override fun onInterrupt() = Unit

    private fun inspect() {
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: return
        when (pkg) {
            packageName -> return
            in SYSTEM_PACKAGES -> guardSettings(root, pkg)
            else -> guardUrl(root, pkg)
        }
    }

    private fun guardSettings(root: AccessibilityNodeInfo, pkg: String) {
        // Solo se arma con todos los permisos, para no impedir la configuración inicial.
        val admin = ComponentName(this, AppDeviceAdminReceiver::class.java)
        val armed = getSystemService(DevicePolicyManager::class.java).isAdminActive(admin) &&
            Settings.canDrawOverlays(this)
        if (!armed) return

        val grace = GraceWindow.remaining()
        if (grace > 0) {
            // Expulsa al usuario al vencer la gracia aunque no haya más eventos.
            handler.removeCallbacks(recheck)
            handler.postDelayed(recheck, grace + 100)
            return
        }
        fun shows(text: String) = root.findAccessibilityNodeInfosByText(text).isNotEmpty()
        if (!shows(getString(R.string.app_name))) return
        // Las listas de apps también muestran el nombre: solo se bloquea si es una pantalla
        // propia (desinstalador, detalle de accesibilidad o con botones peligrosos).
        val dangerous = "packageinstaller" in pkg ||
            shows(getString(R.string.acc_desc).take(30)) ||
            DANGER_WORDS.any(::shows)
        if (dangerous) block(GLOBAL_ACTION_HOME, getString(R.string.reason_settings, pkg))
    }

    private fun guardUrl(root: AccessibilityNodeInfo, pkg: String) {
        var bars = URL_BAR_IDS[pkg].orEmpty()
            .flatMap { root.findAccessibilityNodeInfosByViewId("$pkg:id/$it") }
        if (bars.isEmpty()) bars = buildList { findBars(root, isBrowser(pkg), this, 0) }
        // Con foco = el usuario aún escribe (o hay autocompletado).
        val hit = bars.any { !it.isFocused && isBlocked((it.text ?: it.contentDescription ?: "").toString()) }
        if (hit) block(GLOBAL_ACTION_BACK, getString(R.string.reason_site, pkg))
    }

    private fun findBars(node: AccessibilityNodeInfo, browser: Boolean, out: MutableList<AccessibilityNodeInfo>, depth: Int) {
        // No se recorre el contenido web: evita falsos positivos y lentitud.
        if (depth > 30 || node.className?.contains("WebView") == true) return
        val id = node.viewIdResourceName.orEmpty().lowercase()
        // Fuera de navegadores solo cuentan IDs de barra URL, no cualquier EditText.
        if (URL_HINTS.any { it in id } || (browser && node.isEditable)) out.add(node)
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { findBars(it, browser, out, depth + 1) }
        }
    }

    private fun isBrowser(pkg: String) = browserCache.getOrPut(pkg) {
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
            .addCategory(Intent.CATEGORY_BROWSABLE).setPackage(pkg)
        packageManager.queryIntentActivities(web, 0).isNotEmpty()
    }

    private fun block(action: Int, reason: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastBlock < 1000) return
        lastBlock = now
        performGlobalAction(action)
        // El retraso evita que el BACK cierre la propia pantalla de bloqueo.
        handler.postDelayed({
            // Si el usuario ya está en CandadoWeb, no se le tapa la app.
            if (rootInActiveWindow?.packageName == packageName) return@postDelayed
            startActivity(Intent(this, BlockScreenActivity::class.java)
                .putExtra("reason", reason)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
        }, 250)
    }

    private companion object {
        // One UI reparte Ajustes en varios paquetes.
        val SYSTEM_PACKAGES = setOf(
            "com.android.settings", "com.samsung.android.settings", "com.samsung.accessibility",
            "com.google.android.packageinstaller", "com.samsung.android.packageinstaller",
            "com.android.packageinstaller", "com.samsung.android.lool"
        )
        val DANGER_WORDS = listOf(
            "Desinstalar", "Forzar detención", "Forzar cierre", "Forzar parada", "Desactivar",
            "Uninstall", "Force stop", "Deactivate"
        )
        val URL_BAR_IDS = mapOf(
            "com.android.chrome" to listOf("url_bar"),
            "com.sec.android.app.sbrowser" to listOf("location_bar_edit_text"),
            "org.mozilla.firefox" to listOf("mozac_browser_toolbar_url_view"),
            "com.brave.browser" to listOf("url_bar"),
            "com.microsoft.emmx" to listOf("url_bar"),
            "com.opera.browser" to listOf("url_field")
        )
        val URL_HINTS = listOf("url_bar", "url_field", "url_view", "toolbar_url", "address_bar", "addressbar", "location_bar_edit")
    }
}
