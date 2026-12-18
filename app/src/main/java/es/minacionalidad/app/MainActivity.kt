package es.minacionalidad.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.minacionalidad.app.ui.AssessoriaTela
import es.minacionalidad.app.ui.AssuntosTela
import es.minacionalidad.app.ui.Bandeira
import es.minacionalidad.app.ui.Botao
import es.minacionalidad.app.ui.ContaTela
import es.minacionalidad.app.ui.Cor
import es.minacionalidad.app.ui.Dados
import es.minacionalidad.app.ui.ErrosTela
import es.minacionalidad.app.ui.EvolucaoTela
import es.minacionalidad.app.ui.Inicio
import es.minacionalidad.app.ui.Login
import es.minacionalidad.app.ui.PedirNotificacoes
import es.minacionalidad.app.ui.PerguntaTela
import es.minacionalidad.app.ui.PrivacidadeTela
import es.minacionalidad.app.ui.FontesTela
import es.minacionalidad.app.ui.ResultadoTela
import es.minacionalidad.app.ui.TemaMiNacionalidad
import es.minacionalidad.app.ui.Txt

class MainActivity : ComponentActivity() {
    private val vm: AppVM by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) lerAbrir(intent)
        setContent { TemaMiNacionalidad { App(vm) } }
    }

    // Toque na notificação com o app já aberto
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        lerAbrir(intent)
    }

    /** A notificação diária manda abrir=dia: abre direto na pergunta do dia. */
    private fun lerAbrir(intent: Intent?) {
        val abrir = intent?.getStringExtra("abrir") ?: return
        intent.removeExtra("abrir")
        vm.abrirPeloAviso(abrir)
    }

    override fun onStop() {
        super.onStop()
        vm.audio.parar()
    }
}

@Composable
fun App(vm: AppVM) {
    Box(Modifier.fillMaxSize().background(Cor.Creme)) {
        when (vm.estado) {
            Estado.CARREGANDO -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Bandeira(56.dp) }
            Estado.FORA -> Login(vm)
            Estado.DENTRO -> Dentro(vm)
        }
        AnimatedVisibility(vm.toast != null, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(20.dp), enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cor.Vinho).padding(16.dp)) {
                Txt(vm.toast.orEmpty(), 17.sp, FontWeight.SemiBold, Color.White)
            }
        }
    }
}

@Composable
private fun Dentro(vm: AppVM) {
    BackHandler(enabled = vm.tela != Tela.INICIO) { vm.voltar() }
    val p = vm.perfil
    if (vm.erroCarregar) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
            Bandeira(48.dp)
            Txt(vm.t("errCarregar"), 18.sp, FontWeight.SemiBold)
            Botao(vm.t("tentarDeNovo"), { vm.carregarConta() })
        }
        return
    }
    // Nome e nacionalidade são obrigatórios antes de treinar
    if (p.nome.isBlank() || p.nac.isEmpty() || vm.tela == Tela.DADOS) {
        Dados(vm) { vm.ir(Tela.INICIO) }
        return
    }
    // Depois do perfil, antes do Início: pede para ativar as notificações (uma vez)
    if (vm.mostrarPedirNotif) {
        PedirNotificacoes(vm)
        return
    }
    var t = vm.tela
    if (t == Tela.PERGUNTA && vm.sessao == null) t = Tela.INICIO
    if (t == Tela.RESULTADO && vm.resultado == null) t = Tela.INICIO
    if (t == Tela.AJUDA && !vm.ligado("ajuda")) t = Tela.INICIO
    if (t == Tela.ASSUNTOS && !vm.ligado("assuntos")) t = Tela.INICIO
    if (t == Tela.ERROS && !vm.ligado("erros")) t = Tela.INICIO
    if (t == Tela.EVOLUCAO && !vm.ligado("evolucao")) t = Tela.INICIO
    when (t) {
        Tela.INICIO, Tela.DADOS -> Inicio(vm)
        Tela.ASSUNTOS -> AssuntosTela(vm)
        Tela.PERGUNTA -> PerguntaTela(vm)
        Tela.RESULTADO -> ResultadoTela(vm)
        Tela.ERROS -> ErrosTela(vm)
        Tela.EVOLUCAO -> EvolucaoTela(vm)
        Tela.AJUDA -> AssessoriaTela(vm)
        Tela.CONTA -> ContaTela(vm)
        Tela.PRIVACIDADE -> PrivacidadeTela(vm)
        Tela.FONTES -> FontesTela(vm)
    }
}
