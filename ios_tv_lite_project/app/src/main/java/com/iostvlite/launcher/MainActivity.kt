package com.iostvlite.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val bg = Color.rgb(9, 13, 22)
    private val card = Color.rgb(28, 36, 52)
    private val white = Color.WHITE
    private val muted = Color.rgb(170, 183, 205)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        buildHome()
    }

    private fun buildHome() {
        val scroll = ScrollView(this).apply { setBackgroundColor(bg) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 24, 36, 28)
        }
        scroll.addView(root)
        root.addView(text("iOS TV", 34f, white, true))
        root.addView(text("LITE  •  ГЛАВНЫЙ ЭКРАН", 13f, muted, false))
        root.addView(text("Ваши приложения", 21f, white, true).apply {
            setPadding(0, 28, 0, 12)
        })

        val apps = listOf(
            Triple("YouTube", "com.google.android.youtube.tv", "com.google.android.youtube"),
            Triple("Twitch", "tv.twitch.android.app", ""),
            Triple("Кинопоиск", "ru.kinopoisk", ""),
            Triple("HAP VPN", "com.hapvpn", "")
        )
        apps.forEach { (label, pkg, fallback) ->
            root.addView(actionButton(label) { launchApp(pkg, fallback) })
        }

        root.addView(text("iOS Store · Магазин приложений", 21f, white, true).apply {
            setPadding(0, 24, 0, 10)
        })
        root.addView(actionButton("Установить APK с USB") { chooseApk() })
        root.addView(actionButton("Мои установленные приложения") { showInstalledApps() })
        root.addView(text(
            "Локальный магазин: выбор APK с флешки и установка через системный установщик Android.",
            13f, muted, false
        ).apply { setPadding(4, 12, 4, 0) })
        setContentView(scroll)
        root.post { root.getChildAt(3).requestFocus() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

    private fun actionButton(label: String, action: () -> Unit) =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 17f
            setTextColor(white)
            setBackgroundColor(card)
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = true
            isFocusableInTouchMode = true
            setPadding(24, 8, 24, 8)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 62
            ).apply { bottomMargin = 10 }
            setOnClickListener { action() }
            setOnFocusChangeListener { v, focused ->
                v.alpha = if (focused) 1f else 0.82f
                v.scaleX = if (focused) 1.015f else 1f
                v.scaleY = if (focused) 1.015f else 1f
            }
        }

    private fun launchApp(primary: String, secondary: String) {
        for (pkg in listOf(primary, secondary).filter { it.isNotBlank() }) {
            packageManager.getLaunchIntentForPackage(pkg)?.let {
                startActivity(it)
                return
            }
        }
        Toast.makeText(this, "Приложение не найдено или не установлено", Toast.LENGTH_LONG).show()
    }

    private fun chooseApk() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/vnd.android.package-archive"
        }
        try { startActivityForResult(intent, 41) }
        catch (_: Exception) {
            Toast.makeText(this, "Не удалось открыть выбор файлов", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Retained for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41 && resultCode == RESULT_OK) {
            val uri: Uri = data?.data ?: return
            if (!packageManager.canRequestPackageInstalls()) {
                startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:$packageName")
                })
                Toast.makeText(this, "Разрешите установку и выберите APK повторно", Toast.LENGTH_LONG).show()
                return
            }
            try {
                startActivity(Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                })
            } catch (_: Exception) {
                Toast.makeText(this, "Не удалось открыть APK", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showInstalledApps() {
        val apps = packageManager.getInstalledApplications(0).mapNotNull { info ->
            val launch = packageManager.getLaunchIntentForPackage(info.packageName) ?: return@mapNotNull null
            packageManager.getApplicationLabel(info).toString() to launch
        }.sortedBy { it.first.lowercase() }
        if (apps.isEmpty()) return
        AlertDialog.Builder(this).setTitle("Установленные приложения")
            .setItems(apps.map { it.first }.toTypedArray()) { _, index ->
                startActivity(apps[index].second)
            }.setNegativeButton("Закрыть", null).show()
    }
}
