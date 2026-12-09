package es.minacionalidad.app.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * "Ouvir" a pergunta (só aparece com a chave "ouvir" ligada no painel).
 * Toca o arquivo gravado com a voz do ElevenLabs; se não existir, usa a voz do celular em espanhol da Espanha.
 */
class Audio(private val ctx: Context) {
    private var player: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsPronto = false
    private var pendente: String? = null

    fun tocar(url: String, texto: String, semVoz: () -> Unit) {
        parar()
        val p = MediaPlayer()
        player = p
        try {
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            p.setDataSource(url)
            p.setOnPreparedListener { if (player === it) it.start() }
            p.setOnErrorListener { mp, _, _ -> if (player === mp) { parar(); falar(texto, semVoz) }; true }
            p.prepareAsync()
        } catch (e: Exception) {
            parar(); falar(texto, semVoz)
        }
    }

    private fun falar(texto: String, semVoz: () -> Unit) {
        val limpo = texto.replace("…", "...")
        val t = tts
        if (t != null && ttsPronto) { t.speak(limpo, TextToSpeech.QUEUE_FLUSH, null, "pergunta"); return }
        pendente = limpo
        if (t == null) {
            tts = TextToSpeech(ctx.applicationContext) { status ->
                val tt = tts ?: return@TextToSpeech
                if (status == TextToSpeech.SUCCESS && tt.setLanguage(Locale("es", "ES")) >= TextToSpeech.LANG_AVAILABLE) {
                    tt.setSpeechRate(0.85f)
                    ttsPronto = true
                    pendente?.let { tt.speak(it, TextToSpeech.QUEUE_FLUSH, null, "pergunta") }
                } else semVoz()
                pendente = null
            }
        }
    }

    fun parar() {
        player?.let { try { it.stop() } catch (_: Exception) {}; it.release() }
        player = null
        try { tts?.stop() } catch (_: Exception) {}
    }

    fun fechar() {
        parar()
        tts?.shutdown(); tts = null; ttsPronto = false
    }
}
