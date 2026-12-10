package es.minacionalidad.app.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import es.minacionalidad.app.MainActivity
import es.minacionalidad.app.R

class PushServico : FirebaseMessagingService() {

    /** Token novo: guarda; o app manda para o Supabase quando abrir com login. */
    override fun onNewToken(token: String) {
        getSharedPreferences("minac.app", Context.MODE_PRIVATE).edit().putBoolean("push.enviar", true).apply()
    }

    /** Com o app aberto o Android não mostra sozinho: mostramos aqui. */
    override fun onMessageReceived(msg: RemoteMessage) {
        val n = msg.notification ?: return
        if (!Push.permitido(this)) return
        val abrir = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .apply { msg.data["abrir"]?.let { putExtra("abrir", it) } },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notif = NotificationCompat.Builder(this, Push.CANAL)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setColor(0xFFED1C2A.toInt())
            .setContentTitle(n.title)
            .setContentText(n.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(n.body))
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(this).notify(1, notif) } catch (_: SecurityException) { }
    }
}
