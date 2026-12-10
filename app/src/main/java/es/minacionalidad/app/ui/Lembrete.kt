package es.minacionalidad.app.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.app.NotificationManagerCompat
import es.minacionalidad.app.AppVM

/**
 * Pede a permissão de notificação (Android 13+). Se a pessoa já recusou antes, ou é Android
 * mais antigo com notificações desligadas, abre a tela de notificações do app nas configurações.
 */
@Composable
fun rememberLigarLembrete(vm: AppVM): () -> Unit {
    val ctx = LocalContext.current
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.atualizarPush() }
    // Ao voltar das configurações, confere de novo
    val dono = LocalLifecycleOwner.current
    DisposableEffect(dono) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) vm.atualizarPush() }
        dono.lifecycle.addObserver(obs)
        onDispose { dono.lifecycle.removeObserver(obs) }
    }
    return {
        val sistemaLigado = NotificationManagerCompat.from(ctx).areNotificationsEnabled()
        if (Build.VERSION.SDK_INT >= 33 && !vm.jaPediuPermissao()) {
            vm.marcarPedido()
            pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (Build.VERSION.SDK_INT >= 33 || !sistemaLigado) {
            abrirAjustes(ctx)
        } else vm.atualizarPush()
    }
}

internal fun abrirAjustes(ctx: android.content.Context) {
    val i = if (Build.VERSION.SDK_INT >= 26) Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
    else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${ctx.packageName}"))
    try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
}

/** Cartão do Resultado, aparece uma vez só depois de estudar. */
@Composable
fun CartaoLembrete(vm: AppVM) {
    val ligar = rememberLigarLembrete(vm)
    Cartao(espaco = 10.dp) {
        Txt(vm.t("lemT"), 20.sp, FontWeight.Bold, fonte = Grotesk, altura = 1.25f)
        Txt(vm.t("lemS"), 16.sp, cor = Cor.Texto2, altura = 1.5f)
        Botao(vm.t("lemSim"), { vm.lembreteOferecido(); ligar() }, Modifier.fillMaxWidth(), Cor.Vermelho, Color.White, raio = 14.dp, size = 17.sp, peso = FontWeight.Bold)
        BotaoLinha(vm.t("agoraNao"), vm::lembreteOferecido, Modifier.fillMaxWidth())
    }
}

/** Linha da Conta. */
@Composable
fun LinhaLembrete(vm: AppVM) {
    val ligar = rememberLigarLembrete(vm)
    BotaoLinha(vm.t(if (vm.pushLigado) "lemLigado" else "lemLigar"), ligar, Modifier.fillMaxWidth(), altura = 54.dp)
}
