package es.minacionalidad.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import es.minacionalidad.app.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Notificações. O Firebase só entrega a mensagem no celular; quem guarda os celulares
 * (tabela push_tokens) e decide quando mandar é o Supabase (função lembrete-diario).
 */
object Push {
    const val CANAL = "lembretes"

    /** Configurado = o app foi registrado no Firebase e os valores estão no build. */
    val configurado: Boolean get() = BuildConfig.FCM_APP_ID.isNotEmpty() && BuildConfig.FCM_API_KEY.isNotEmpty()

    fun iniciar(ctx: Context) {
        criarCanal(ctx)
        if (!configurado || FirebaseApp.getApps(ctx).isNotEmpty()) return
        try {
            FirebaseApp.initializeApp(
                ctx,
                FirebaseOptions.Builder()
                    .setApplicationId(BuildConfig.FCM_APP_ID)
                    .setApiKey(BuildConfig.FCM_API_KEY)
                    .setProjectId(BuildConfig.FCM_PROJECT_ID)
                    .setGcmSenderId(BuildConfig.FCM_SENDER_ID)
                    .build(),
            )
        } catch (e: Exception) {
            android.util.Log.w("MiNacionalidad", "firebase", e)
        }
    }

    private fun criarCanal(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val nome = when (ctx.getSharedPreferences("minac.app", Context.MODE_PRIVATE).getString("idioma", "es")) {
            "pt" -> "Lembrete diário"; "en" -> "Daily reminder"; else -> "Recordatorio diario"
        }
        nm.createNotificationChannel(NotificationChannel(CANAL, nome, NotificationManager.IMPORTANCE_DEFAULT))
    }

    /** Antes do Android 13 não precisa pedir; a pessoa pode ter desligado nas configurações. */
    fun permitido(ctx: Context): Boolean {
        val sistema = androidx.core.app.NotificationManagerCompat.from(ctx).areNotificationsEnabled()
        if (Build.VERSION.SDK_INT < 33) return sistema
        return sistema && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun token(): String? {
        if (!configurado) return null
        return try {
            suspendCancellableCoroutine { c ->
                FirebaseMessaging.getInstance().token
                    .addOnSuccessListener { c.resume(it) }
                    .addOnFailureListener { c.resume(null) }
            }
        } catch (_: Exception) { null }
    }

    fun apagarToken() {
        if (!configurado) return
        try { FirebaseMessaging.getInstance().deleteToken() } catch (_: Exception) { }
    }
}
