package es.minacionalidad.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import es.minacionalidad.app.AppVM
import es.minacionalidad.app.BuildConfig
import es.minacionalidad.app.Tela
import es.minacionalidad.app.logica.ASSUNTOS
import es.minacionalidad.app.logica.LETRAS
import es.minacionalidad.app.logica.Modo
import es.minacionalidad.app.logica.NOTA_PASSA
import es.minacionalidad.app.logica.Resultado
import es.minacionalidad.app.logica.SIM_SEGUNDOS
import kotlinx.coroutines.delay

/** Uma pergunta (Estudar, prova de treino, erros, pergunta do dia e por assunto). Tela limpa, sem enfeites. */
@Composable
fun PerguntaTela(vm: AppVM) {
    val s = vm.sessao ?: return
    val sim = s.modo == Modo.SIMULADO
    val id = s.ids[s.i]
    val q = vm.banco.porId.getValue(id)
    val escolhida = s.ans[id]
    val respondida = escolhida != null
    val revela = !sim && respondida
    val ultima = s.i == s.ids.size - 1
    val acertou = escolhida == q.certa
    val exp = vm.banco.explicacoes[vm.lang]?.get(id)
    val titulo = when (s.modo) {
        Modo.SIMULADO -> vm.t("provaTreino")
        Modo.ERROS -> vm.t("tx_erros")
        Modo.DIA -> vm.t("perguntaDia")
        Modo.ASSUNTO -> ASSUNTOS.firstOrNull { it.n == s.n }?.curto?.get(vm.lang) ?: vm.t("tx_estudar")
        Modo.TREINO -> vm.t("tx_estudar")
    }
    var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    if (sim) LaunchedEffect(s.inicio) { while (true) { agora = System.currentTimeMillis(); delay(1000) } }
    val resta = (SIM_SEGUNDOS - ((agora - s.inicio) / 1000).toInt()).coerceAtLeast(0)
    if (sim && resta <= 0) LaunchedEffect(Unit) { vm.terminar() }
    val rolagem = rememberScrollState()
    LaunchedEffect(s.i) { rolagem.scrollTo(0) }

    fun responder(k: Int) {
        if (!sim && respondida) return
        vm.sessao = s.copy(ans = s.ans + (id to k))
        if (!sim) vm.registrarResposta(id, k == q.certa, s.modo)
    }
    fun proxima() { vm.audio.parar(); if (!ultima) vm.sessao = s.copy(i = s.i + 1) else vm.terminar() }

    Column(Modifier.fillMaxSize().background(Cor.Creme).statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rolagem).padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BotaoLinha(vm.t("sair"), { vm.voltar() }, altura = 48.dp)
                Spacer(Modifier.weight(1f))
                if (sim) Txt("${vm.t("tempo")}: ${resta / 60}:${(resta % 60).toString().padStart(2, '0')}", 17.sp, FontWeight.Bold, if (resta < 300) Cor.Erro else Cor.Vinho)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Txt("$titulo · ${vm.t("perguntaN", "a" to s.i + 1, "b" to s.ids.size)}", 16.sp, FontWeight.SemiBold, Cor.Texto2)
                Barra((s.i + if (respondida) 1 else 0).toFloat() / s.ids.size, altura = 8.dp, fundo = Cor.Linha)
            }
            Txt(q.texto, 24.sp, FontWeight.Bold, altura = 1.35f)
            if (vm.ligado("ouvir")) Botao(vm.t("ouvir"), { vm.audio.tocar(vm.sb.urlAudio(id), q.texto) { vm.avisar(vm.t("semVoz")) } },
                fundo = Color.White, cor = Cor.Vinho, borda = Cor.Vinho, altura = 48.dp, raio = 99.dp, size = 17.sp, icone = { Icone(Ico.SOM, Cor.Vinho, 22.dp) })

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                q.opcoes.forEachIndexed { k, texto ->
                    var bg = Color.White; var borda = Cor.Linha; var bBg = Cor.Cinza; var bCor = Cor.Vinho
                    if (revela) {
                        if (k == q.certa) { bg = Cor.VerdeClaro; borda = Cor.Verde; bBg = Cor.Verde; bCor = Color.White }
                        else if (k == escolhida) { bg = Cor.ErroClaro; borda = Cor.Erro; bBg = Cor.Erro; bCor = Color.White }
                    } else if (sim && k == escolhida) { bg = Cor.RosaClaro; borda = Cor.Vinho; bBg = Cor.Vinho; bCor = Color.White }
                    val shape = RoundedCornerShape(16.dp)
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(shape).background(bg).border(2.dp, borda, shape)
                            .clickable(enabled = !revela, role = Role.RadioButton) { responder(k) }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(Modifier.size(34.dp).clip(CircleShape).background(bBg), contentAlignment = Alignment.Center) { Txt(LETRAS[k], 16.sp, FontWeight.Bold, bCor, altura = 1f) }
                        Txt(texto, 19.sp, altura = 1.35f)
                    }
                }
            }

            if (revela) Cartao(fundo = if (acertou) Cor.VerdeClaro else Cor.ErroClaro, raio = 18.dp, espaco = 10.dp) {
                Txt(if (acertou) vm.t("acertou") else vm.t("errou"), 22.sp, FontWeight.Bold, if (acertou) Cor.Verde else Cor.Erro)
                Txt("${vm.t("certaE")} ${LETRAS[q.certa]}) ${q.opcoes[q.certa]}", 17.sp, FontWeight.SemiBold)
                if (exp != null) {
                    Column {
                        Txt(vm.t("porQue"), 15.sp, FontWeight.Bold)
                        Txt(exp.p, 17.sp, cor = Cor.Texto2, altura = 1.55f)
                    }
                    if (exp.l.isNotEmpty()) Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xB3FFFFFF)).padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icone(Ico.LAMPADA, Color(0xFFB08000), 20.dp)
                        Txt("${vm.t("lembrar")} ${exp.l}", 16.sp, altura = 1.5f)
                    }
                }
            }

            if (sim) MapaProva(vm)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (sim && s.i > 0) BotaoLinha(vm.t("voltar"), { vm.sessao = s.copy(i = s.i - 1) }, Modifier.weight(1f), altura = 60.dp, peso = FontWeight.Bold)
            val pode = sim || respondida
            Botao(
                if (sim) (if (ultima) vm.t("terminarProva") else vm.t("proxima")) else (if (ultima) vm.t("verResultado") else vm.t("proxima")),
                ::proxima, Modifier.weight(2f), fundo = if (sim && ultima) Cor.Amarelo else Cor.Vermelho, cor = if (sim && ultima) Cor.Vinho else Color.White,
                altura = 60.dp, ativo = pode,
            )
        }
    }
}

/** As 25 da prova numa faixa que rola para o lado (toque para voltar a uma). */
@Composable
private fun MapaProva(vm: AppVM) {
    val s = vm.sessao ?: return
    val feitas = s.ids.count { s.ans[it] != null }
    val lista = rememberLazyListState()
    LaunchedEffect(s.i) { lista.animateScrollToItem((s.i - 2).coerceAtLeast(0)) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Txt(vm.t("tocarNumero", "a" to feitas, "b" to s.ids.size), 15.sp, cor = Cor.Texto2)
        LazyRow(state = lista, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(s.ids) { k, x ->
                val feita = s.ans[x] != null; val cur = k == s.i
                val shape = RoundedCornerShape(12.dp)
                Box(
                    Modifier.size(46.dp).clip(shape).background(if (feita) Cor.Vinho else Color.White)
                        .border(2.dp, if (cur) Cor.Amarelo else if (feita) Cor.Vinho else Cor.LinhaForte, shape)
                        .clickable(role = Role.Button) { vm.sessao = s.copy(i = k) }
                        .semantics { contentDescription = vm.t("perguntaAria", "n" to k + 1) },
                    contentAlignment = Alignment.Center,
                ) { Txt("${k + 1}", 16.sp, FontWeight.Bold, if (feita) Color.White else Cor.Vinho, altura = 1f) }
            }
        }
    }
}

@Composable
fun ResultadoTela(vm: AppVM) {
    val r: Resultado = vm.resultado ?: return
    val sim = r.modo == Modo.SIMULADO
    val passou = r.score >= NOTA_PASSA
    var compartilhar by remember { mutableStateOf(false) }

    Pagina {
        Cartao(fundo = if (sim) (if (passou) Cor.Verde else Cor.Erro) else Cor.Vinho, raio = 24.dp, padding = PaddingValues(horizontal = 20.dp, vertical = 32.dp), espaco = 10.dp) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Txt(if (sim) (if (passou) vm.t("passou") else vm.t("naoPassou")) else if (r.score == r.n) vm.t("acertouTudo") else vm.t("muitoBem"),
                    34.sp, FontWeight.Bold, Color.White, Grotesk, 1.1f, TextAlign.Center)
                Txt(vm.t("acertouN", "a" to r.score, "b" to r.n), 22.sp, FontWeight.SemiBold, Color.White, alinhar = TextAlign.Center)
                Txt(if (sim) (if (passou) vm.t("resPassou") else vm.t("resNaoPassou")) else vm.t("resEstudo"), 16.sp, cor = Cor.RosaClaro, alinhar = TextAlign.Center, altura = 1.5f)
            }
        }
        if (sim) Botao(vm.t("mandarWa"), { compartilhar = true }, Modifier.fillMaxWidth(), Color.White, Cor.Verde, Cor.Verde, altura = 60.dp, icone = { Icone(Ico.WHATSAPP, Cor.Verde, 24.dp) })

        if (vm.ligado("ajuda")) Cartao(fundo = Cor.AmareloClaro, espaco = 10.dp) {
            val (ti, su, cta) = if (sim) Triple("pProvaT", "pProvaS", "pProvaC") else Triple("pEstT", "pEstS", "pEstC")
            Txt(vm.t(ti), 21.sp, FontWeight.Bold, fonte = Grotesk, altura = 1.25f)
            Txt(vm.t(su), 16.sp, cor = Cor.Texto2, altura = 1.5f)
            Botao(vm.t(cta), { vm.ir(Tela.AJUDA) }, Modifier.fillMaxWidth(), Cor.Amarelo, Cor.Vinho, raio = 14.dp, size = 17.sp, peso = FontWeight.ExtraBold)
        }

        if (!sim && vm.oferecerLembrete) CartaoLembrete(vm)

        if (r.erradas.isNotEmpty()) {
            Txt(vm.t("oQueErrou"), 20.sp, FontWeight.Bold)
            r.erradas.forEach { w ->
                Cartao(raio = 16.dp, padding = PaddingValues(16.dp), espaco = 8.dp) {
                    Txt(w.q, 17.sp, FontWeight.SemiBold)
                    Txt("${vm.t("voceMarcou")} ${w.sua.ifEmpty { vm.t("semResposta") }}", 16.sp, cor = Cor.Erro)
                    Txt("${vm.t("certaE")} ${w.certa}", 16.sp, FontWeight.Bold, Cor.Verde)
                }
            }
            Txt(vm.t("vaoParaErros", "e" to vm.t("tx_erros")), 15.sp, cor = Cor.Texto2)
        }
        Botao(vm.t("voltarInicio"), { vm.ir(Tela.INICIO) }, Modifier.fillMaxWidth(), Color.White, Cor.Vinho, Cor.Vinho, altura = 60.dp)
    }
    if (compartilhar) Compartilhar(vm, r.score) { compartilhar = false }
}

@Composable
private fun Compartilhar(vm: AppVM, score: Int, fechar: () -> Unit) {
    val ctx = LocalContext.current
    Dialog(onDismissRequest = fechar) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Cartao(fundo = Cor.Amarelo, raio = 24.dp, padding = PaddingValues(horizontal = 22.dp, vertical = 28.dp), espaco = 10.dp) {
                Logo(30.dp, 18.sp, Cor.Vinho, quadrado = true)
                Txt(vm.t("shareTitulo", "n" to score), 30.sp, FontWeight.Bold, fonte = Grotesk, altura = 1.1f)
                Txt(vm.t("shareSub", "h" to BuildConfig.SITE_URL.removePrefix("https://")), 16.sp)
            }
            Botao(vm.t("abrirWa"), { enviarWhatsApp(ctx, vm.t("shareTexto", "n" to score, "url" to BuildConfig.SITE_URL)); fechar() }, Modifier.fillMaxWidth(), Cor.Verde, altura = 60.dp)
            Botao(vm.t("agoraNao"), fechar, Modifier.fillMaxWidth(), Color.White, Cor.Vinho, altura = 52.dp, peso = FontWeight.SemiBold)
        }
    }
}

/** Abre o WhatsApp com o texto; se não tiver WhatsApp, abre a escolha do Android. */
fun enviarWhatsApp(ctx: Context, texto: String) {
    val base = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, texto) }
    for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
        try { ctx.startActivity(Intent(base).setPackage(pkg)); return } catch (_: Exception) { }
    }
    try { ctx.startActivity(Intent.createChooser(base, null)) } catch (_: Exception) { }
}
