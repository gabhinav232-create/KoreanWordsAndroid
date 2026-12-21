package com.abhinav.koreanwords

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.TimePickerDialog
import android.app.WallpaperManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import java.io.File
import java.io.FileOutputStream
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var pendingReminderTime: Pair<Int, Int>? = null
    private val wallpaperPickerRequest = 702

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(18, 6, 31)
        window.navigationBarColor = android.graphics.Color.rgb(11, 4, 20)

        ReminderScheduler.createChannel(this)
        webView = WebView(this)
        webView.setBackgroundColor(android.graphics.Color.rgb(11, 4, 20))
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.settings.allowContentAccess = true
        webView.settings.loadsImagesAutomatically = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        webView.isVerticalScrollBarEnabled = false
        webView.isHorizontalScrollBarEnabled = false
        webView.addJavascriptInterface(AndroidBridge(), "AndroidBridge")

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url
                return if (url.scheme == "http" || url.scheme == "https") {
                    try { startActivity(Intent(Intent.ACTION_VIEW, url)) } catch (_: Exception) {}
                    true
                } else false
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?, callback: ValueCallback<Array<Uri>>?, params: FileChooserParams?
            ): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
                startActivityForResult(Intent.createChooser(intent, "Choose wallpaper"), 701)
                return true
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                val content = view ?: return
                if (customView != null) { callback?.onCustomViewHidden(); return }
                customView = content
                customViewCallback = callback
                (this@MainActivity.webView.parent as? android.view.ViewGroup)?.addView(content, FrameLayout.LayoutParams(-1, -1))
                this@MainActivity.webView.visibility = View.GONE
                window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                )
            }

            override fun onHideCustomView() { exitFullscreen() }
        }

        setContentView(webView)
        if (savedInstanceState == null) webView.loadUrl("file:///android_asset/index.html")
        else webView.restoreState(savedInstanceState)
        KoreanWordWidget.updateAll(this)
    }

    inner class AndroidBridge {
        @JavascriptInterface fun enableDailyReminder() {
            runOnUiThread {
                val prefs = getSharedPreferences("korean_word_reminder", MODE_PRIVATE)
                val hour = prefs.getInt("hour", 9)
                val minute = prefs.getInt("minute", 0)
                TimePickerDialog(this@MainActivity, { _, selectedHour, selectedMinute ->
                    pendingReminderTime = selectedHour to selectedMinute
                    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 812)
                    } else {
                        saveReminder(selectedHour, selectedMinute)
                    }
                }, hour, minute, false).show()
            }
        }

        @JavascriptInterface fun disableDailyReminder() {
            runOnUiThread {
                ReminderScheduler.cancel(this@MainActivity)
                Toast.makeText(this@MainActivity, "Daily Korean word reminder turned off", Toast.LENGTH_SHORT).show()
            }
        }

        @JavascriptInterface fun useCurrentWallpaper() {
            runOnUiThread {
                try {
                    val drawable = WallpaperManager.getInstance(this@MainActivity).drawable
                    if (drawable == null) throw IllegalStateException("Current wallpaper is unavailable")
                    saveDrawableAsWallpaper(drawable)
                    openLiveWallpaperPicker()
                } catch (e: Exception) {
                    Toast.makeText(this@MainActivity, "Could not read current wallpaper. Try choosing a photo instead.", Toast.LENGTH_LONG).show()
                }
            }
        }

        @JavascriptInterface fun chooseLockWallpaper() {
            runOnUiThread {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "image/*"
                }
                startActivityForResult(intent, wallpaperPickerRequest)
            }
        }

        @JavascriptInterface fun applyLockWallpaper() {
            runOnUiThread { openLiveWallpaperPicker() }
        }

        @JavascriptInterface fun removeLockWallpaperBackground() {
            runOnUiThread {
                File(filesDir, LockScreenWallpaperService.BACKGROUND_FILE).delete()
                Toast.makeText(this@MainActivity, "Custom lock-screen background cleared", Toast.LENGTH_SHORT).show()
            }
        }

        @JavascriptInterface fun refreshHomeWidget() {
            runOnUiThread {
                KoreanWordWidget.refreshNow(this@MainActivity)
                Toast.makeText(this@MainActivity, "Home-screen widget refreshed", Toast.LENGTH_SHORT).show()
            }
        }

        @JavascriptInterface fun getTodayShownWords(): String = WordRepository.shownTodayJson(this@MainActivity)
        @JavascriptInterface fun getTodayShownCount(): Int = WordRepository.shownTodayCount(this@MainActivity)
        @JavascriptInterface fun getShownHistory(): String {
            val prefs = getSharedPreferences("shown_words_history", MODE_PRIVATE)
            return prefs.getString("days", "{}") ?: "{}"
        }
    }

    private fun saveDrawableAsWallpaper(drawable: Drawable) {
        val width = resources.displayMetrics.widthPixels.coerceAtLeast(720)
        val height = resources.displayMetrics.heightPixels.coerceAtLeast(1280)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        FileOutputStream(File(filesDir, LockScreenWallpaperService.BACKGROUND_FILE)).use {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it)
        }
        bitmap.recycle()
    }

    private fun openLiveWallpaperPicker() {
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                android.content.ComponentName(this@MainActivity, LockScreenWallpaperService::class.java))
        }
        try { startActivity(intent) }
        catch (_: Exception) { Toast.makeText(this, "Your device does not provide the live wallpaper picker.", Toast.LENGTH_LONG).show() }
    }

    private fun saveReminder(hour: Int, minute: Int) {
        ReminderScheduler.saveAndSchedule(this, hour, minute)
        pendingReminderTime = null
        val display = String.format("%02d:%02d", hour, minute)
        Toast.makeText(this, "Daily Korean word reminder set for $display", Toast.LENGTH_LONG).show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 812) {
            val time = pendingReminderTime
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED && time != null) {
                saveReminder(time.first, time.second)
            } else {
                pendingReminderTime = null
                Toast.makeText(this, "Allow notifications to receive the daily word reminder", Toast.LENGTH_LONG).show()
            }
        }
    }

    @Deprecated("Deprecated by Android; retained for compatibility")
    override fun onBackPressed() {
        if (customView != null) exitFullscreen() else if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    @Deprecated("Deprecated by Android; required for WebView file chooser")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == wallpaperPickerRequest) {
            if (resultCode == RESULT_OK && data?.data != null) {
                try {
                    contentResolver.openInputStream(data.data!!)?.use { input ->
                        FileOutputStream(File(filesDir, LockScreenWallpaperService.BACKGROUND_FILE)).use { output -> input.copyTo(output) }
                    }
                    openLiveWallpaperPicker()
                } catch (_: Exception) {
                    Toast.makeText(this, "Could not load that image", Toast.LENGTH_LONG).show()
                }
            }
        }
        if (requestCode == 701) {
            val uri = if (resultCode == RESULT_OK) data?.data else null
            fileCallback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
            fileCallback = null
        }
    }

    private fun exitFullscreen() {
        val v = customView ?: return
        (v.parent as? android.view.ViewGroup)?.removeView(v)
        customView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        webView.visibility = View.VISIBLE
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        fileCallback?.onReceiveValue(null)
        webView.destroy()
        super.onDestroy()
    }
}
