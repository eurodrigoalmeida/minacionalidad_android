package es.minacionalidad.app.data

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import es.minacionalidad.app.BuildConfig
import java.security.MessageDigest
import java.util.UUID

/** A pessoa fechou a janela do Google sem escolher conta: não é erro, só não entra. */
class LoginCancelado : Exception("cancelado")

/**
 * Login com Google pelo Credential Manager (janela nativa do Android, sem navegador).
 * Devolve o id_token e o nonce cru; o Supabase confere o nonce (o Google recebe o hash).
 * Funciona só depois que o cliente Android (pacote + SHA-1) existir no Google Cloud.
 */
object LoginGoogle {
    suspend fun pedirToken(activity: Activity): Pair<String, String> {
        val nonce = UUID.randomUUID().toString()
        val hash = MessageDigest.getInstance("SHA-256").digest(nonce.toByteArray()).joinToString("") { "%02x".format(it) }
        val opcao = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).setNonce(hash).build()
        val pedido = GetCredentialRequest.Builder().addCredentialOption(opcao).build()
        val resp = try {
            CredentialManager.create(activity).getCredential(activity, pedido)
        } catch (e: GetCredentialCancellationException) {
            throw LoginCancelado()
        }
        val cred = resp.credential
        if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return GoogleIdTokenCredential.createFrom(cred.data).idToken to nonce
        }
        throw IllegalStateException("credencial inesperada: ${cred.type}")
    }
}
