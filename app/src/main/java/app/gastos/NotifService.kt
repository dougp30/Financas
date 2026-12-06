package app.gastos

import android.app.Notification
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONArray

// Lê as notificações, guarda só as de dinheiro (Pix/compra com "R$") e descarta o resto.
class NotifService : NotificationListenerService() {
    override fun onNotificationPosted(s: StatusBarNotification) {
        val n = s.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val ex = n.extras
        val txt = (ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT))?.toString() ?: return
        if (!txt.contains("R$")) return
        if (s.packageName !in PKGS && !PADRAO.containsMatchIn(txt)) return
        synchronized(LOCK) {
            if (!seen.add(s.key + "|" + s.postTime)) return
            if (seen.size > 100) seen.remove(seen.first())
            val p = getSharedPreferences("q", Context.MODE_PRIVATE)
            val a = JSONArray(p.getString("l", "[]"))
            a.put(txt)
            p.edit().putString("l", a.toString()).commit()
        }
    }
    companion object {
        val LOCK = Any()
        val seen = LinkedHashSet<String>()
        // Pacotes do C6 e da Carteira Google; outras notificações só passam se tiverem cara de Pix/compra
        val PKGS = setOf("com.c6bank.app", "com.google.android.apps.walletnfcrel")
        val PADRAO = Regex("pix|compra aprovada|compra no", RegexOption.IGNORE_CASE)
    }
}
