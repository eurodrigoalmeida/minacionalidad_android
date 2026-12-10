package es.minacionalidad.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import es.minacionalidad.app.AppVM
import es.minacionalidad.app.data.Push
import es.minacionalidad.app.logica.escolherVarianteNotif
import org.json.JSONArray

private const val SINO = "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.94 1.94 0 0 0 3.4 0"
private const val ESTRELA = "M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1-4.4-4.3 6.1-.9z"
private const val JORNAL = "M4 4h12v16H6a2 2 0 0 1-2-2zM16 8h4v10a2 2 0 0 1-2 2M8 8h4M8 12h4M8 16h2"
private val AzulClaro = Color(0xFFE6EEF8)
private val Azul = Color(0xFF1E4F8F)
private val AmareloIcone = Color(0xFFFFF1C7)

/**
 * Tela que pede para ativar as notificações, depois de completar o perfil e antes do Início.
 * Teste A/B (protótipo V7, quadros "2b"): A = notificação de exemplo; B = novidades da nacionalidade em destaque.
 * Registra no Supabase (registrar_pedido_notif) quem viu e o que respondeu; o resultado fica no painel > Notificações.
 */
@Composable
fun PedirNotificacoes(vm: AppVM) {
    val ctx = LocalContext.current
    var variante by remember { mutableStateOf<String?>(null) }
    var aguardandoAjustes by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val versao = try {
            val arr = vm.sb.select("config_site", "select=value&key=eq.notif_versao") as JSONArray
            if (arr.length() > 0) arr.getJSONObject(0).optString("value") else "teste"
        } catch (_: Exception) { "teste" }
        val v = escolherVarianteNotif(versao, vm.sb.sessao?.userId.orEmpty())
        variante = v
        vm.registrarPedidoNotif(v, null)
    }

    fun responder(ok: Boolean) {
        val v = variante ?: return
        vm.registrarPedidoNotif(v, if (ok) "ativou" else "negou")
        if (ok) vm.avisar(vm.t("nf_ok"))
        vm.fecharPedirNotif()
        vm.atualizarPush()
    }

    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> responder(ok) }

    // Quem já recusou antes (ou Android antigo) vai para as configurações; ao voltar, confere
    val dono = LocalLifecycleOwner.current
    DisposableEffect(dono) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME && aguardandoAjustes) { aguardandoAjustes = false; responder(Push.permitido(ctx)) }
        }
        dono.lifecycle.addObserver(obs)
        onDispose { dono.lifecycle.removeObserver(obs) }
    }

    val ativar: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 33 && !vm.jaPediuPermissao()) {
            vm.marcarPedido()
            pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            aguardandoAjustes = true
            abrirAjustes(ctx)
        }
    }
    val agoraNao: () -> Unit = {
        variante?.let { vm.registrarPedidoNotif(it, "agora_nao") }
        vm.fecharPedirNotif()
    }

    when (variante) {
        null -> Box(Modifier.fillMaxSize().background(Cor.Creme))
        "b" -> VersaoB(vm, ativar, agoraNao)
        else -> VersaoA(vm, ativar, agoraNao)
    }
}

@Composable
private fun VersaoA(vm: AppVM, ativar: () -> Unit, agoraNao: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Cor.Creme).statusBarsPadding().verticalScroll(rememberScrollState())
            .navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Cor.RosaClaro).padding(horizontal = 16.dp, vertical = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AvisoExemplo(vm.t("nf_hora"), vm.t("nf_ex1"), "¿Cómo se llama el rey de España?")
            Box(Modifier.alpha(0.6f).scale(0.94f)) {
                AvisoExemplo(vm.t("nf_ontem"), vm.t("nf_ex2"), "¿Cuál es la capital de la comunidad autónoma de Andalucía?")
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Titulo(vm.t("nfA_t"))
            Txt(vm.t("nfA_s"), 17.sp, cor = Cor.Texto2, altura = 1.5f)
        }
        Item(JORNAL, AzulClaro, Azul, vm.t("nf_nov"), vm.t("nfA_novS"))
        Spacer(Modifier.size(4.dp))
        Botoes(vm, ativar, agoraNao)
    }
}

@Composable
private fun VersaoB(vm: AppVM, ativar: () -> Unit, agoraNao: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Cor.Creme).verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)).background(Cor.Vermelho)
                .statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(Modifier.size(72.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { Icone(SINO, Cor.Vermelho, 38.dp) }
            Titulo(vm.t("nfB_t"), 32.sp, Color.White)
            Txt(vm.t("nfB_s"), 17.sp, cor = Color.White, altura = 1.5f)
        }
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Txt(vm.t("nfB_rec"), 14.sp, FontWeight.ExtraBold, Cor.Vermelho)
            Item(JORNAL, AzulClaro, Azul, vm.t("nf_nov"), vm.t("nfB_novS"))
            Item(ESTRELA, AmareloIcone, Cor.Ouro, vm.t("nf_dia"), vm.t("nfB_diaS"))
            Spacer(Modifier.size(8.dp))
            Botoes(vm, ativar, agoraNao)
        }
    }
}

@Composable
private fun ColumnScope.Botoes(vm: AppVM, ativar: () -> Unit, agoraNao: () -> Unit) {
    Botao(vm.t("nf_sim"), ativar, Modifier.fillMaxWidth(), altura = 60.dp, size = 19.sp, icone = { Icone(SINO, Color.White, 22.dp) })
    Botao(vm.t("agoraNao"), agoraNao, Modifier.fillMaxWidth(), fundo = Color.Transparent, cor = Cor.Texto2, altura = 52.dp, size = 17.sp, peso = FontWeight.SemiBold)
}

@Composable
private fun Item(icone: String, fundo: Color, cor: Color, titulo: String, sub: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(fundo), contentAlignment = Alignment.Center) { Icone(icone, cor, 22.dp) }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Txt(titulo, 18.sp, FontWeight.Bold, Cor.Vinho, altura = 1.3f)
            Txt(sub, 15.sp, cor = Cor.Texto2, altura = 1.4f)
        }
    }
}

/** Notificação de exemplo, como aparece no celular. A pergunta fica sempre em espanhol. */
@Composable
private fun AvisoExemplo(hora: String, titulo: String, pergunta: String) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().shadow(12.dp, shape, ambientColor = Cor.Vinho, spotColor = Cor.Vinho).clip(shape).background(Color.White)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Cor.Vermelho), contentAlignment = Alignment.Center) { Icone(ESTRELA, Color.White, 22.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Txt("Mi Nacionalidad", 13.sp, cor = Cor.Texto3)
                Txt(hora, 13.sp, cor = Cor.Texto3)
            }
            Txt(titulo, 16.sp, FontWeight.Bold, Color(0xFF1F1A1B), altura = 1.3f)
            Txt(pergunta, 15.sp, cor = Cor.Texto2, altura = 1.35f)
        }
    }
}
