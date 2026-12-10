package es.minacionalidad.app.ui

import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import es.minacionalidad.app.AppVM
import es.minacionalidad.app.Perfil
import es.minacionalidad.app.Tela
import es.minacionalidad.app.logica.NOTA_PASSA
import es.minacionalidad.app.logica.calcular
import es.minacionalidad.app.logica.diasSeguidos
import es.minacionalidad.app.logica.feitasHoje
import es.minacionalidad.app.logica.hojeMadrid
import es.minacionalidad.app.logica.notaDaProva
import es.minacionalidad.app.logica.motivoDoDia
import es.minacionalidad.app.logica.perguntaDoDia
import java.time.LocalDate

/** Texto do cartão da data da prova. */
fun textoProva(vm: AppVM, p: Perfil): Pair<String, String> {
    if (p.dataProva.isEmpty()) return vm.t("provaQuando") to vm.t("provaQuandoSub")
    val dias = try { (LocalDate.parse(p.dataProva).toEpochDay() - hojeMadrid().toEpochDay()).toInt() } catch (_: Exception) { return vm.t("provaQuando") to vm.t("provaQuandoSub") }
    val titulo = when {
        dias > 1 -> vm.t("provaFaltam", "n" to dias)
        dias == 1 -> vm.t("provaAmanha")
        dias == 0 -> vm.t("provaHoje")
        else -> vm.t("provaComoFoi")
    }
    return titulo to vm.t("provaMeta", "n" to p.meta)
}

private val PITCH_INICIO = listOf(Triple("p1t", "p1s", "p1c"), Triple("p2t", "p2s", "p2c"), Triple("p3t", "p3s", "p3c"), Triple("p4t", "p4s", "p4c"))

/** Chamada de ajuda (muda a cada dia). Só com a chave "ajuda" ligada no painel. */
@Composable
fun AjudaInicio(vm: AppVM, modifier: Modifier = Modifier) {
    if (!vm.ligado("ajuda")) return
    val (ti, su, cta) = PITCH_INICIO[(hojeMadrid().toEpochDay() % PITCH_INICIO.size).toInt()]
    LinhaCartao(modifier, fundo = Cor.AmareloClaro, onClick = { vm.ir(Tela.AJUDA) }) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Cor.Amarelo), contentAlignment = Alignment.Center) { Icone(Ico.WHATSAPP, Cor.Vinho, 24.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Txt(vm.t(ti), 17.sp, FontWeight.ExtraBold, altura = 1.3f)
            Txt(vm.t(su), 15.sp, cor = Cor.Texto2)
            Txt(vm.t(cta) + " →", 15.sp, FontWeight.ExtraBold, modifier = Modifier.padding(top = 3.dp))
        }
    }
}

@Composable
fun Inicio(vm: AppVM) {
    val c = calcular(vm.banco, vm.log)
    val comProva = vm.ligado("prova")
    val np = if (comProva) notaDaProva(vm.log, vm.history) else null
    // Sem prova de treino ligada, volta a mostrar a estimativa pelas respostas
    val nota: Int? = if (comProva) np?.nota else if (c.temNota) c.nota else null
    val apto = nota != null && nota >= NOTA_PASSA
    val primeiro = vm.perfil.nome.trim().split(" ").firstOrNull().orEmpty()
    val dia = perguntaDoDia(vm.banco)
    val motivo = motivoDoDia(vm.banco, vm.lang)
    val (provaT, provaS) = textoProva(vm, vm.perfil)
    val meta = vm.perfil.meta.coerceAtLeast(1)
    val hoje = feitasHoje(vm.log)
    val seguidos = diasSeguidos(vm.log)
    val alvos = remember { AlvosGuia() }
    val rolagem = rememberScrollState()

    // Guia na primeira vez que a pessoa chega ao Início
    LaunchedEffect(Unit) { if (!vm.guiaVisto()) { delay(500); vm.guia = true } }

    CompositionLocalProvider(LocalAlvosGuia provides alvos) { Box(Modifier.fillMaxSize()) {
    Pagina(rolagem) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(24.dp, 20.sp, assinatura = vm.ligado("assinatura"))
            Spacer(Modifier.weight(1f))
            Box(Modifier.alvoGuia("conta").size(44.dp).clip(CircleShape).clickable(role = Role.Button) { vm.ir(Tela.CONTA) }, contentAlignment = Alignment.Center) {
                Avatar(vm.foto, vm.perfil.nome, 40.dp)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Saudação sempre em espanhol, em qualquer idioma do app
            Titulo(if (primeiro.isNotEmpty()) "¡Hola, $primeiro!" else "¡Hola!")
            Txt(vm.t("h5_sub", "a" to c.st.size, "b" to vm.banco.todosIds.size, "m" to meta), 16.sp, cor = Cor.Texto2)
        }

        // Meta de hoje + Continuar estudando
        if (vm.ligado("estudar")) Cartao(Modifier.alvoGuia("estudar"), fundo = Cor.Vermelho) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(vm.t("h5_meta"), 14.sp, FontWeight.Bold, Color.White, modifier = Modifier.weight(1f))
                if (seguidos > 0) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Txt(if (seguidos == 1) vm.t("h5_dia1") else vm.t("h5_dias", "n" to seguidos), 14.sp, FontWeight.SemiBold, Color.White)
                    Icone(Ico.FOGO, Color.White, 16.dp)
                }
            }
            Text(buildAnnotatedString {
                append(hoje.toString())
                withStyle(SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.Normal, color = Color.White)) { append(" " + if (hoje >= meta) vm.t("h5_batida") else vm.t("h5_de", "m" to meta)) }
            }, fontFamily = Grotesk, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 44.sp, color = Color.White)
            Barra(hoje / meta.toFloat(), Cor.Amarelo, Color.White.copy(alpha = 0.3f), 14.dp)
            Botao(vm.t("h5_continuar"), vm::estudar, Modifier.fillMaxWidth(), Color.White, Cor.Vermelho, altura = 58.dp, raio = 16.dp, size = 19.sp, icone = { Icone(Ico.LIVRO, Cor.Vermelho, 22.dp) })
        }

        // Grade de atalhos grandes
        val atalhos = buildList<@Composable (Modifier) -> Unit> {
            if (comProva) add { m ->
                Atalho(m.alvoGuia("prova"), Cor.Amarelo, null, { vm.prova() }) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { Icone(Ico.RELOGIO, Cor.Vinho, 28.dp) }
                    Column { Txt(vm.t("tx_prova"), 19.sp, FontWeight.ExtraBold, altura = 1.2f); Txt(vm.t("tx_provaSub"), 14.sp, modifier = Modifier.padding(top = 3.dp)) }
                }
            }
            add { m ->
                val clique: (() -> Unit)? = when {
                    nota != null && vm.ligado("evolucao") -> ({ vm.ir(Tela.EVOLUCAO) })
                    nota == null && comProva -> ({ vm.prova() })
                    else -> null
                }
                Atalho(m.alvoGuia("nota"), Cor.Vinho, null, clique) {
                    Txt(if (comProva) vm.t("tn_titulo") else vm.t("tx_nota"), 14.sp, cor = Cor.RosaClaro, altura = 1.25f)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(buildAnnotatedString {
                            append(nota?.toString() ?: "–")
                            withStyle(SpanStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, color = Cor.RosaTexto)) { append(" " + vm.t("tx_de25")) }
                        }, fontFamily = Grotesk, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 40.sp, color = Color.White, maxLines = 1)
                        if (nota != null) Box(
                            Modifier.clip(CircleShape).background(if (apto) Cor.Amarelo else Color.Transparent)
                                .border(2.dp, if (apto) Cor.Amarelo else Color.White, CircleShape).padding(horizontal = 8.dp, vertical = 3.dp),
                        ) { Txt(if (apto) vm.t("apto") else vm.t("naoApto"), 12.sp, FontWeight.ExtraBold, if (apto) Cor.Vinho else Color.White, altura = 1.1f, maxLinhas = 1) }
                    }
                    BarraNota(nota, 8.dp)
                    val rodape = when {
                        nota != null && vm.ligado("evolucao") -> vm.t("tx_verEvol") + " →"
                        nota == null && comProva -> vm.t("tn_primeira") + " →"
                        else -> null
                    }
                    if (rodape != null) Txt(rodape, 13.sp, FontWeight.Bold, Cor.Amarelo, altura = 1.25f)
                }
            }
            if (vm.ligado("assuntos")) add { m ->
                Atalho(m.alvoGuia("assuntos"), Color.White, Cor.Linha, { vm.ir(Tela.ASSUNTOS) }) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(Cor.RosaClaro), contentAlignment = Alignment.Center) { Icone(Ico.GRADE, Cor.Vinho, 28.dp) }
                    Column { Txt(vm.t("tx_assunto"), 19.sp, FontWeight.ExtraBold, altura = 1.2f); Txt(vm.t("h5_temas"), 14.sp, modifier = Modifier.padding(top = 3.dp)) }
                }
            }
            if (vm.ligado("erros")) add { m ->
                Atalho(m.alvoGuia("erros"), Color.White, Cor.Linha, { vm.ir(Tela.ERROS) }) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0xFFFCE7E9)), contentAlignment = Alignment.Center) { Icone(Ico.ALERTA, Cor.Erro, 28.dp) }
                    Column { Txt(vm.t("tx_erros"), 19.sp, FontWeight.ExtraBold, altura = 1.2f); Txt("${c.errIds.size} ${vm.t("tx_paraRevisar")}", 14.sp, modifier = Modifier.padding(top = 3.dp)) }
                }
            }
        }
        atalhos.chunked(2).forEach { par ->
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                par.forEach { it(Modifier.weight(1f).fillMaxHeight()) }
                if (par.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        AjudaInicio(vm, Modifier.alvoGuia("ajuda"))

        Cartao(borda = Cor.Linha) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF1C7)), contentAlignment = Alignment.Center) { Icone(ESTRELA, Cor.Ouro, 20.dp) }
                Column {
                    Txt(vm.t("tx_dia"), 14.sp, FontWeight.Bold, Cor.Ouro)
                    // Data especial: diz por que é esta pergunta hoje
                    if (motivo != null) Txt(motivo, 14.sp, cor = Cor.Texto2)
                }
            }
            Txt(dia.texto, 18.sp, FontWeight.SemiBold)
            Botao(vm.t("tx_responder"), vm::dia, Modifier.fillMaxWidth(), Color.White, Cor.Vinho, Cor.Vinho, altura = 50.dp, raio = 14.dp, size = 17.sp)
        }

        LinhaCartao(borda = Cor.Linha, onClick = { vm.ir(Tela.CONTA) }) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFE6EEF8)), contentAlignment = Alignment.Center) { Icone(Ico.CALENDARIO, Color(0xFF1E4F8F), 24.dp) }
            Column(Modifier.weight(1f)) { Txt(provaT, 18.sp, FontWeight.Bold); Txt(provaS, 15.sp, cor = Cor.Texto2) }
            Icone(SETA, Cor.Vinho, 22.dp, 2.5f)
        }
    }
    if (vm.guia) Guia(vm, alvos, rolagem)
    } }

}

private const val ESTRELA = "M12 3l2.8 5.7 6.2.9-4.5 4.4 1 6.2L12 17.3 6.5 20.2l1-6.2L3 9.6l6.2-.9z"
private const val SETA = "M9 6l6 6-6 6"

/** Atalho grande da grade do Início (3e). */
@Composable
private fun Atalho(modifier: Modifier, fundo: Color, borda: Color?, onClick: (() -> Unit)?, conteudo: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier.heightIn(min = 156.dp).clip(shape).background(fundo)
            .then(if (borda != null) Modifier.border(2.dp, borda, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = conteudo,
    )
}

/** Barra da nota com a linha branca no 15 (60%). */
@Composable
private fun BarraNota(nota: Int?, grossura: androidx.compose.ui.unit.Dp = 14.dp) {
    var largura by remember { mutableIntStateOf(0) }
    val dens = LocalDensity.current
    Box(Modifier.fillMaxWidth().height(grossura + 10.dp).onSizeChanged { largura = it.width }, contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxWidth().height(grossura).clip(CircleShape).background(Color(0x38FFFFFF))) {
            Box(Modifier.fillMaxWidth((nota ?: 0) / 25f).fillMaxHeight().clip(CircleShape).background(Cor.Amarelo))
        }
        Box(Modifier.offset(x = with(dens) { (largura * 0.6f).toDp() }).width(3.dp).height(grossura + 10.dp).clip(RoundedCornerShape(2.dp)).background(Color.White))
    }
}
