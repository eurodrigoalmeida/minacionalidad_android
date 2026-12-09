package es.minacionalidad.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import es.minacionalidad.app.logica.hojeMadrid
import es.minacionalidad.app.logica.notaDaProva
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
fun AjudaInicio(vm: AppVM) {
    if (!vm.ligado("ajuda")) return
    val (ti, su, cta) = PITCH_INICIO[(hojeMadrid().toEpochDay() % PITCH_INICIO.size).toInt()]
    LinhaCartao(fundo = Cor.AmareloClaro, onClick = { vm.ir(Tela.AJUDA) }) {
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
    val (mF, mL, mX) = if (comProva) Triple("tn_folga", "tn_limite", "tn_falta") else Triple("tx_msgFolga", "tx_msgLimite", "tx_msgFalta")
    val msg = when {
        nota == null -> if (comProva) vm.t("tn_semProva") else vm.t("semNota")
        nota >= 20 -> vm.t(mF)
        apto -> vm.t(mL)
        else -> vm.t(mX, "n" to (NOTA_PASSA - nota))
    }
    val primeiro = vm.perfil.nome.trim().split(" ").firstOrNull().orEmpty()
    val dia = perguntaDoDia(vm.banco)
    val (provaT, provaS) = textoProva(vm, vm.perfil)
    val quando = np?.let { if (it.dias <= 0) vm.t("tn_hoje") else if (it.dias == 1) vm.t("tn_ontem") else vm.t("tn_ha", "n" to it.dias) }
    val estimativa = np != null && np.depois > 0 && c.temNota && c.nota != np.nota

    Pagina {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(24.dp, 20.sp, assinatura = vm.ligado("assinatura"))
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button) { vm.ir(Tela.CONTA) }, contentAlignment = Alignment.Center) {
                Avatar(vm.foto, vm.perfil.nome, 40.dp)
            }
        }
        // Saudação sempre em espanhol, em qualquer idioma do app
        Titulo(if (primeiro.isNotEmpty()) "¡Hola, $primeiro!" else "¡Hola!", modifier = Modifier.padding(top = 4.dp))

        if (vm.ligado("estudar")) LinhaCartao(fundo = Cor.Vermelho, onClick = vm::estudar) {
            Icone(Ico.LIVRO, Color.White, 34.dp)
            Column { Txt(vm.t("tx_estudar"), 22.sp, FontWeight.Bold, Color.White, altura = 1.2f); Txt(vm.t("tx_estudarSub"), 15.sp, cor = Color.White) }
        }
        if (comProva) LinhaCartao(borda = Cor.Vinho, onClick = vm::prova) {
            Icone(Ico.RELOGIO, Cor.Vinho, 34.dp)
            Column { Txt(vm.t("tx_prova"), 22.sp, FontWeight.Bold, altura = 1.2f); Txt(vm.t("tx_provaSub"), 15.sp, cor = Cor.Texto2) }
        }
        AjudaInicio(vm)

        // Cartão da nota (o único bloco vinho forte)
        Cartao(fundo = Cor.Vinho, raio = 22.dp, padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 22.dp),
            onClick = if (vm.ligado("evolucao") && nota != null) ({ vm.ir(Tela.EVOLUCAO) }) else null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(if (comProva) vm.t("tn_titulo") else vm.t("tx_nota"), 16.sp, cor = Cor.RosaClaro, modifier = Modifier.weight(1f))
                if (nota != null) Box(
                    Modifier.clip(CircleShape).background(if (apto) Cor.Amarelo else Color.Transparent)
                        .border(2.dp, if (apto) Cor.Amarelo else Color.White, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
                ) { Txt(if (apto) vm.t("apto") else vm.t("naoApto"), 16.sp, FontWeight.ExtraBold, if (apto) Cor.Vinho else Color.White, altura = 1.1f) }
            }
            Text(buildAnnotatedString {
                append(nota?.toString() ?: "–")
                withStyle(SpanStyle(fontSize = 24.sp, color = Cor.RosaTexto)) { append(" " + vm.t("tx_de25")) }
            }, fontFamily = Grotesk, fontWeight = FontWeight.Bold, fontSize = 56.sp, lineHeight = 60.sp, color = Color.White)
            BarraNota(nota)
            Txt(vm.t("tx_linha") + (quando?.let { " $it." } ?: ""), 13.sp, cor = Cor.RosaTexto)
            Txt(msg, 18.sp, FontWeight.SemiBold, Color.White)
            if (estimativa) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x1AFFFFFF)).padding(12.dp)) {
                Txt(vm.t("tn_desde", "n" to c.nota), 15.sp, cor = Cor.RosaClaro)
            }
            if (np?.refazer == true && !estimativa) Txt(vm.t("tn_velha"), 15.sp, cor = Cor.RosaClaro)
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (comProva) {
                    val forte = nota == null || np?.refazer == true
                    Botao(if (nota == null) vm.t("tn_primeira") else vm.t("tn_nova"), vm::prova,
                        fundo = if (forte) Cor.Amarelo else Color.Transparent, cor = if (forte) Cor.Vinho else Color.White,
                        borda = if (forte) null else Color(0x99FFFFFF), altura = 48.dp, size = 16.sp)
                }
                if (vm.ligado("evolucao") && nota != null) Txt(vm.t("tx_verEvol"), 15.sp, FontWeight.SemiBold, Color.White, sublinhado = true)
            }
        }

        val mostrarAssuntos = vm.ligado("assuntos")
        val mostrarErros = vm.ligado("erros")
        if (mostrarAssuntos || mostrarErros) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (mostrarAssuntos) Cartao(Modifier.weight(1f).heightIn(min = 130.dp), borda = Cor.Linha, onClick = { vm.ir(Tela.ASSUNTOS) }, espaco = 10.dp) {
                Icone(Ico.GRADE, Cor.Vinho, 30.dp)
                Txt(vm.t("tx_assunto"), 18.sp, FontWeight.Bold, altura = 1.25f)
            }
            if (mostrarErros) Cartao(Modifier.weight(1f).heightIn(min = 130.dp), borda = Cor.Linha, onClick = { vm.ir(Tela.ERROS) }, espaco = 10.dp) {
                Icone(Ico.ALERTA, Cor.Erro, 30.dp)
                Txt(vm.t("tx_erros"), 18.sp, FontWeight.Bold, altura = 1.25f)
                Txt("${c.errIds.size} ${vm.t("tx_paraRevisar")}", 15.sp, cor = Cor.Texto2)
            }
        }

        Cartao {
            Txt(vm.t("tx_dia"), 14.sp, FontWeight.Bold, Cor.Ouro)
            Txt(dia.texto, 19.sp, FontWeight.SemiBold)
            Botao(vm.t("tx_responder"), vm::dia, Modifier.fillMaxWidth(), Color.White, Cor.Vinho, Cor.Vinho, altura = 52.dp, raio = 14.dp, size = 17.sp)
        }

        LinhaCartao(onClick = { vm.ir(Tela.CONTA) }) {
            Icone(Ico.CALENDARIO, Cor.Vinho, 30.dp)
            Column { Txt(provaT, 18.sp, FontWeight.Bold); Txt(provaS, 15.sp, cor = Cor.Texto2) }
        }

        BotaoLinha(vm.t("tx_conta"), { vm.ir(Tela.CONTA) }, Modifier.fillMaxWidth())
    }
}

/** Barra da nota com a linha branca no 15 (60%). */
@Composable
private fun BarraNota(nota: Int?) {
    var largura by remember { mutableIntStateOf(0) }
    val dens = LocalDensity.current
    Box(Modifier.fillMaxWidth().height(24.dp).onSizeChanged { largura = it.width }, contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(Color(0x38FFFFFF))) {
            Box(Modifier.fillMaxWidth((nota ?: 0) / 25f).fillMaxHeight().clip(CircleShape).background(Cor.Amarelo))
        }
        Box(Modifier.offset(x = with(dens) { (largura * 0.6f).toDp() }).width(3.dp).height(24.dp).clip(RoundedCornerShape(2.dp)).background(Color.White))
    }
}
