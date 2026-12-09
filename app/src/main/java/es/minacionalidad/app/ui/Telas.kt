package es.minacionalidad.app.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.minacionalidad.app.AppVM
import es.minacionalidad.app.Tela
import es.minacionalidad.app.logica.NOTA_PASSA
import es.minacionalidad.app.logica.calcular
import es.minacionalidad.app.logica.diaMes
import es.minacionalidad.app.logica.eHispano
import es.minacionalidad.app.logica.eIbero
import es.minacionalidad.app.logica.hojeMadrid
import es.minacionalidad.app.logica.nomePais
import es.minacionalidad.app.logica.tOf
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
private fun Cabecalho(vm: AppVM, titulo: String, sub: String? = null) {
    BotaoLinha(vm.t("voltar"), { vm.voltar() }, altura = 48.dp)
    Titulo(titulo)
    if (sub != null) Txt(sub, 17.sp, cor = Cor.Texto2, altura = 1.5f)
}

// ---------- POR ASSUNTO ----------
@Composable
fun AssuntosTela(vm: AppVM) {
    val c = calcular(vm.banco, vm.log)
    Pagina {
        Cabecalho(vm, vm.t("tx_assunto"), vm.t("assuntosSub"))
        c.tarefas.forEach { t ->
            Cartao(onClick = { vm.assunto(t.assunto.n) }, espaco = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconeAssunto(t.assunto.n)
                    Txt(t.assunto.curto.getValue(vm.lang), 20.sp, FontWeight.Bold, altura = 1.2f, modifier = Modifier.weight(1f))
                    Pilula(vm.t(t.tag.chave), Color(t.tag.fundo), Color(t.tag.cor))
                }
                Txt(t.assunto.desc.getValue(vm.lang), 15.sp, cor = Cor.Texto2)
                Barra(t.cov / 100f)
                Txt(vm.t("jaViu", "a" to t.seen, "b" to t.total), 15.sp, cor = Cor.Texto2)
            }
        }
    }
}

// ---------- MEUS ERROS ----------
@Composable
fun ErrosTela(vm: AppVM) {
    val c = calcular(vm.banco, vm.log)
    fun falhas(id: Int) = c.st.getValue(id).let { it.att - it.ok }
    val lista = c.errIds.sortedByDescending { falhas(it) }.take(60)
    Pagina {
        Cabecalho(vm, vm.t("tx_erros"), if (lista.isNotEmpty()) vm.t("errosSubClique") else vm.t("errosSub"))
        if (lista.isNotEmpty()) {
            Botao(vm.t("revisarAgora"), vm::revisarErros, Modifier.fillMaxWidth(), Cor.Amarelo, Cor.Vinho, altura = 60.dp)
            lista.forEach { id ->
                val n = tOf(id); val f = falhas(id)
                LinhaCartao(onClick = { vm.revisarDesde(id) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            IconeAssunto(n, 34.dp, 18.dp)
                            Txt(es.minacionalidad.app.logica.ASSUNTOS.firstOrNull { it.n == n }?.curto?.get(vm.lang).orEmpty(), 14.sp, FontWeight.Bold, Cor.Texto2, modifier = Modifier.weight(1f))
                            Pilula(if (f <= 1) vm.t("errouVez") else vm.t("errouVezes", "n" to f), Cor.ErroClaro, Cor.Erro, 13.sp)
                        }
                        Txt(vm.banco.porId.getValue(id).texto, 17.sp, FontWeight.SemiBold)
                        Txt(vm.t("revisarDesta") + " →", 15.sp, FontWeight.Bold, Color(0xFFC4121F))
                    }
                }
            }
        } else {
            Cartao(fundo = Cor.VerdeClaro, espaco = 6.dp) {
                Txt(vm.t("semErros"), 18.sp, FontWeight.Bold, Cor.Verde)
                Txt(vm.t("semErrosSub"), 16.sp, cor = Cor.Texto2)
            }
        }
    }
}

// ---------- MINHA EVOLUÇÃO ----------
@Composable
fun EvolucaoTela(vm: AppVM) {
    val c = calcular(vm.banco, vm.log)
    val ult = vm.history.takeLast(6)
    Pagina {
        Cabecalho(vm, vm.t("evolucao"))
        Cartao(espaco = 14.dp) {
            Txt(vm.t("suasProvas"), 19.sp, FontWeight.Bold)
            Txt("${vm.t("notaHoje")} ${if (c.temNota) "${c.nota} ${vm.t("tx_de25")}" else "–"}", 15.sp, cor = Cor.Texto2)
            if (ult.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().height(170.dp)) {
                    // linha do 15
                    val linha15 = (NOTA_PASSA / 25f * 130f).dp
                    Box(Modifier.align(Alignment.BottomStart).padding(bottom = linha15).fillMaxWidth().height(2.dp).background(Cor.Verde))
                    Txt(vm.t("passaCom"), 13.sp, FontWeight.Bold, Cor.Verde, modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = linha15 + 4.dp).background(Color.White).padding(horizontal = 4.dp))
                    Row(Modifier.fillMaxWidth().align(Alignment.BottomCenter), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                        ult.forEach { h ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Txt("${h.s}", 18.sp, FontWeight.Bold)
                                Box(Modifier.width(44.dp).height((h.s / 25f * 130f).coerceAtLeast(6f).dp).clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(if (h.s >= NOTA_PASSA) Cor.Verde else Cor.Erro))
                            }
                        }
                    }
                }
                HorizontalDivider(color = Cor.Linha, thickness = 2.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ult.forEach { h -> Txt(diaMes(h.at), 14.sp, cor = Cor.Texto2, alinhar = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f)) }
                }
            } else {
                Txt(vm.t("primeiraProvaAqui"), 17.sp, cor = Cor.Texto2)
                if (vm.ligado("prova")) Botao(vm.t("tx_prova"), vm::prova, Modifier.fillMaxWidth(), Cor.Vermelho)
            }
        }
        Cartao(espaco = 4.dp) {
            Txt(vm.t("cadaAssunto"), 19.sp, FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            c.tarefas.forEach { t ->
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconeAssunto(t.assunto.n, 36.dp, 18.dp)
                    Txt(t.assunto.curto.getValue(vm.lang), 17.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Pilula(vm.t(t.tag.chave), Color(t.tag.fundo), Color(t.tag.cor), 15.sp)
                }
                HorizontalDivider(color = Cor.Cinza)
            }
        }
        c.weak?.let { w ->
            val nome = w.assunto.curto.getValue(vm.lang)
            Cartao(fundo = Cor.AmareloClaro) {
                Txt("${vm.t("dica")} $nome.", 17.sp, altura = 1.5f)
                Botao(vm.t("estudarX", "t" to nome), { vm.assunto(w.assunto.n) }, Modifier.fillMaxWidth(), raio = 14.dp, size = 17.sp)
            }
        }
    }
}

private data class Item(val t: String, val ok: Boolean)

// ---------- QUERO AJUDA (só com a chave "ajuda" ligada) ----------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AjudaTela(vm: AppVM) {
    val c = calcular(vm.banco, vm.log)
    val nac = vm.perfil.nac
    val ibero = nac.isEmpty() || eIbero(nac)
    var nome by remember { mutableStateOf(vm.perfil.nome) }
    var wa by remember { mutableStateOf("") }
    var tempo by remember { mutableStateOf<String?>(null) }
    var dele by remember { mutableStateOf<String?>(null) }
    var aceito by remember { mutableStateOf(false) }
    var estado by remember { mutableStateOf("form") }
    var erro by remember { mutableStateOf("") }
    val escopo = rememberCoroutineScope()
    val hispano = nac.isNotEmpty() && eHispano(nac)
    val prazo = if (nac.isNotEmpty()) vm.t(if (ibero) "prazoIbero" else "prazoOutros", "p" to nomePais(nac, vm.lang)) else vm.t("prazoGeral")
    val check = buildList {
        add(Item(vm.t("chkProva"), c.readiness >= 60))
        if (!hispano) add(Item(vm.t("chkDele"), dele == "qDele1"))
        add(Item(vm.t("chkMorar", "n" to if (ibero) 2 else 10), tempo == "qTempo3"))
        add(Item(vm.t("chkDocs"), false))
    }
    val feitos = check.count { it.ok }

    fun enviar() {
        erro = ""
        if (nome.trim().length < 2) { erro = vm.t("errNome"); return }
        if (wa.filter { it.isDigit() }.length < 6) { erro = vm.t("errWa"); return }
        if (!aceito) { erro = vm.t("errAceito"); return }
        estado = "enviando"
        escopo.launch {
            // Para o banco vai o texto em português (é o que o painel mostra)
            val ptT = tempo?.let { vm.tPt(it) }; val ptD = dele?.let { vm.tPt(it) }
            vm.enviarLead(nome.trim(), wa, ptT, ptD, if (c.temNota) c.nota else null).fold(
                onSuccess = { if (vm.perfil.nome.isEmpty()) vm.salvarPerfil(nome = nome.trim()); estado = "ok" },
                onFailure = { e -> erro = if (e.message.orEmpty().contains("muitos")) vm.t("errMuitos") else vm.t("errEnviar"); estado = "form" },
            )
        }
    }

    Pagina {
        BotaoLinha(vm.t("voltar"), { vm.voltar() }, altura = 48.dp)
        Titulo(if (c.readiness >= 80) vm.t("ajudaPronto") else vm.t("ajudaParte"))
        Txt(prazo, 17.sp, cor = Cor.Texto2, altura = 1.55f)
        if (estado == "ok") {
            Cartao(fundo = Cor.VerdeClaro, espaco = 8.dp) {
                Txt(vm.t("pronto"), 20.sp, FontWeight.ExtraBold, Cor.Verde)
                Txt(vm.t("vamosChamar"), 17.sp, cor = Cor.Texto2)
                Botao(vm.t("voltarEstudar"), { vm.ir(Tela.INICIO) }, fundo = Cor.Vinho)
            }
        } else {
            Cartao(espaco = 16.dp) {
                Txt(vm.t("queroEspecialista"), 21.sp, FontWeight.Bold)
                CampoTexto(nome, { nome = it }, vm.t("seuNome"))
                CampoTexto(wa, { wa = it }, vm.t("seuWa"), dica = "+34 600 000 000", tipo = KeyboardType.Phone)
                Opcoes(vm, vm.t("qTempo"), listOf("qTempo1", "qTempo2", "qTempo3"), tempo) { tempo = it }
                if (!hispano) Opcoes(vm, vm.t("qDele"), listOf("qDele1", "qDele2", "qDele3"), dele) { dele = it }
                Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable { aceito = !aceito }, verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(aceito, { aceito = it }, colors = CheckboxDefaults.colors(checkedColor = Cor.Vinho))
                    Txt(vm.t("aceito"), 15.sp, cor = Cor.Texto2, altura = 1.5f, modifier = Modifier.padding(top = 12.dp))
                }
                if (erro.isNotEmpty()) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Cor.ErroClaro).padding(14.dp)) { Txt(erro, 16.sp, FontWeight.SemiBold, Cor.Erro) }
                Botao(if (estado == "enviando") vm.t("enviando") else vm.t("queroAjuda"), ::enviar, Modifier.fillMaxWidth(), Cor.Amarelo, Cor.Vinho, altura = 60.dp, size = 19.sp, peso = FontWeight.ExtraBold, ativo = estado != "enviando")
                Txt("${vm.t("especialistaFala")} ${vm.t("semCompromisso")}", 15.sp, cor = Cor.Texto2)
            }
        }
        Cartao(espaco = 4.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(vm.t("oQuePrecisa"), 18.sp, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Txt(vm.t("aDeB", "a" to feitos, "b" to check.size), 15.sp, FontWeight.Bold, Cor.Texto2)
            }
            Barra(feitos.toFloat() / check.size, Cor.Verde, Cor.Linha, modifier = Modifier.padding(vertical = 8.dp))
            check.forEach { x ->
                Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(if (x.ok) Cor.VerdeClaro else Cor.Cinza), contentAlignment = Alignment.Center) {
                        Txt(if (x.ok) "✓" else "?", 16.sp, FontWeight.Bold, if (x.ok) Cor.Verde else Cor.Texto2, altura = 1f)
                    }
                    Txt(x.t, 17.sp, FontWeight.SemiBold, altura = 1.35f)
                }
                HorizontalDivider(color = Cor.Cinza)
            }
        }
        Cartao(fundo = Cor.Vinho, espaco = 16.dp) {
            listOf("passo1T" to "passo1", "passo2T" to "passo2", "passo3T" to "passo3").forEachIndexed { i, (tt, d) ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Cor.Amarelo), contentAlignment = Alignment.Center) { Txt("${i + 1}", 17.sp, FontWeight.Bold, fonte = Grotesk, altura = 1f) }
                    Column { Txt(vm.t(tt), 17.sp, FontWeight.Bold, Color.White); Txt(vm.t(d), 15.sp, cor = Cor.RosaTexto, altura = 1.5f) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Opcoes(vm: AppVM, rotulo: String, opcoes: List<String>, atual: String?, escolher: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Txt(rotulo, 16.sp, FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            opcoes.forEach { o ->
                val on = atual == o
                Botao(vm.t(o), { escolher(o) }, fundo = if (on) Cor.Vinho else Color.White, cor = if (on) Color.White else Cor.Vinho, borda = if (on) Cor.Vinho else Cor.LinhaForte, altura = 48.dp, raio = 12.dp, size = 16.sp, peso = FontWeight.SemiBold)
            }
        }
    }
}

// ---------- MINHA CONTA ----------
@Composable
fun ContaTela(vm: AppVM) {
    val p = vm.perfil
    val ctx = LocalContext.current
    var confirmarZerar by remember { mutableStateOf(false) }
    var confirmarExcluir by remember { mutableStateOf(false) }
    var excluindo by remember { mutableStateOf(false) }
    val (provaT, _) = textoProva(vm, p)

    Pagina {
        Cabecalho(vm, vm.t("tx_conta"))
        LinhaCartao(fundo = Cor.Vinho) {
            Avatar(vm.foto, p.nome, 64.dp, Color.White, Cor.Vinho)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Txt(p.nome.ifEmpty { "–" }, 22.sp, FontWeight.Bold, Color.White, Grotesk, 1.15f)
                Txt(vm.email, 15.sp, cor = Cor.RosaTexto)
            }
        }
        Cartao {
            Txt(vm.t("idiomaApp"), 18.sp, FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(es.minacionalidad.app.logica.Lang.PT to "Português", es.minacionalidad.app.logica.Lang.EN to "English", es.minacionalidad.app.logica.Lang.ES to "Español").forEach { (l, n) ->
                    val on = vm.lang == l
                    Botao(n, { vm.mudarLang(l) }, Modifier.weight(1f), if (on) Cor.Vinho else Color.White, if (on) Color.White else Cor.Vinho, if (on) Cor.Vinho else Cor.LinhaForte, altura = 52.dp, raio = 14.dp, size = 15.sp)
                }
            }
            Txt(vm.t("perguntasEsp"), 15.sp, cor = Cor.Texto2, altura = 1.5f)
        }
        LinhaCartao(onClick = { vm.ir(Tela.DADOS) }) {
            if (p.nac.isNotEmpty()) BandeiraPais(p.nac)
            Column(Modifier.weight(1f)) {
                Txt(vm.t("nacionalidade").trimEnd(':'), 18.sp, FontWeight.Bold)
                Txt(if (p.nac.isNotEmpty()) nomePais(p.nac, vm.lang) else vm.t("naoInformada"), 17.sp, cor = Cor.Texto2)
            }
            Txt(vm.t("mudar"), 16.sp, FontWeight.SemiBold, sublinhado = true)
        }
        Cartao(onClick = {
            val d = try { LocalDate.parse(p.dataProva) } catch (_: Exception) { hojeMadrid() }
            DatePickerDialog(ctx, { _, a, m, dia -> vm.salvarPerfil(dataProva = LocalDate.of(a, m + 1, dia).toString()) }, d.year, d.monthValue - 1, d.dayOfMonth).show()
        }) {
            Txt(vm.t("provaQuando"), 18.sp, FontWeight.Bold)
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, Cor.LinhaForte, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icone(Ico.CALENDARIO, Cor.Vinho, 24.dp)
                Txt(if (p.dataProva.isNotEmpty()) formatarData(p.dataProva, vm) else vm.t("provaQuandoSub"), 18.sp)
            }
            Txt(if (p.dataProva.isNotEmpty()) provaT else vm.t("mostramosDias"), 15.sp, cor = Cor.Texto2)
        }
        Cartao {
            Txt(vm.t("quantasPorDia"), 18.sp, FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(10, 20, 30).forEach { m ->
                    val on = p.meta == m
                    Botao("$m", { vm.salvarPerfil(meta = m) }, Modifier.weight(1f), if (on) Cor.Vinho else Color.White, if (on) Color.White else Cor.Vinho, if (on) Cor.Vinho else Cor.LinhaForte, altura = 56.dp, raio = 14.dp, size = 20.sp)
                }
            }
        }
        BotaoLinha("${vm.t("comecarZero")} (${vm.t("apagaProgresso")})", { confirmarZerar = true }, Modifier.fillMaxWidth(), altura = 54.dp)
        if (vm.pushDisponivel) LinhaLembrete(vm)
        BotaoLinha(vm.t("verGuia"), vm::abrirGuia, Modifier.fillMaxWidth(), altura = 54.dp)
        BotaoLinha(vm.t("privacidade"), { vm.ir(Tela.PRIVACIDADE) }, Modifier.fillMaxWidth(), altura = 54.dp)
        BotaoLinha(vm.t("sairConta"), { vm.sair() }, Modifier.fillMaxWidth(), altura = 54.dp, peso = FontWeight.Bold)
        Botao(vm.t("excluirConta"), { confirmarExcluir = true }, Modifier.fillMaxWidth(), Color.White, Cor.Erro, Cor.Erro, altura = 54.dp, raio = 14.dp, size = 17.sp, ativo = !excluindo)
        Txt("${vm.t("rodape")} ${vm.t("respDados")}", 14.sp, cor = Cor.Texto2, altura = 1.6f)
    }

    if (confirmarZerar) Confirmar(vm.t("apagarConfirma"), null, vm.t("simApagar"), vm.t("cancelar"), { confirmarZerar = false }) { confirmarZerar = false; vm.zerar() }
    if (confirmarExcluir) Confirmar(vm.t("excluirTitulo"), vm.t("excluirTexto"), vm.t("excluirSim"), vm.t("cancelar"), { confirmarExcluir = false }) {
        confirmarExcluir = false; excluindo = true
        vm.excluirConta { excluindo = false }
    }
}

private fun formatarData(iso: String, vm: AppVM): String = try {
    LocalDate.parse(iso).format(java.time.format.DateTimeFormatter.ofPattern(if (vm.lang == es.minacionalidad.app.logica.Lang.EN) "MMM d, yyyy" else "d MMM yyyy", vm.lang.locale))
} catch (_: Exception) { iso }

@Composable
fun Confirmar(titulo: String, texto: String?, sim: String, nao: String, fechar: () -> Unit, confirmar: () -> Unit) {
    AlertDialog(
        onDismissRequest = fechar,
        containerColor = Color.White,
        title = { Txt(titulo, 20.sp, FontWeight.Bold, fonte = Grotesk) },
        text = if (texto != null) { { Txt(texto, 16.sp, cor = Cor.Texto2, altura = 1.5f) } } else null,
        confirmButton = { TextButton(confirmar) { Txt(sim, 16.sp, FontWeight.Bold, Cor.Erro) } },
        dismissButton = { TextButton(fechar) { Txt(nao, 16.sp, FontWeight.SemiBold) } },
    )
}

// ---------- PRIVACIDADE (provisória, igual ao site) ----------
@Composable
fun PrivacidadeTela(vm: AppVM) {
    Pagina {
        Cabecalho(vm, vm.t("privacidade"))
        Cartao {
            Txt(vm.t("privProvisorio"), 17.sp, altura = 1.6f)
            Txt(vm.t("privTexto"), 17.sp, altura = 1.6f)
            Txt(vm.t("respDados"), 17.sp, altura = 1.6f)
        }
    }
}
