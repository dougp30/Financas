package app.gastos

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.webkit.*
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var pendente: ValueCallback<Array<Uri>>? = null
    private val ouvinte = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> runOnUiThread { enviar() } }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.addJavascriptInterface(Ponte(), "Android")
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(v: WebView?, u: String?) { enviar() }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(w: WebView?, cb: ValueCallback<Array<Uri>>?, p: FileChooserParams?): Boolean {
                pendente = cb
                startActivityForResult(p!!.createIntent(), 1)
                return true
            }
        }
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
        getSharedPreferences("q", Context.MODE_PRIVATE).registerOnSharedPreferenceChangeListener(ouvinte)
        val on = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        if (on == null || !on.contains(packageName)) startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    override fun onResume() { super.onResume(); enviar() }

    // Entrega ao app as notificações guardadas
    private fun enviar() {
        val p = getSharedPreferences("q", Context.MODE_PRIVATE)
        val a: JSONArray
        synchronized(NotifService.LOCK) {
            a = JSONArray(p.getString("l", "[]"))
            if (a.length() == 0) return
            p.edit().putString("l", "[]").commit()
        }
        for (i in 0 until a.length())
            web.evaluateJavascript("window.addFromNotification&&window.addFromNotification(${JSONObject.quote(a.getString(i))})", null)
    }

    override fun onActivityResult(r: Int, c: Int, d: Intent?) {
        if (r == 1) { pendente?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(c, d)); pendente = null }
    }

    inner class Ponte {
        @JavascriptInterface fun exportar(j: String) = runOnUiThread {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, j), "Salvar backup"))
        }
    }
}
