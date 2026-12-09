package es.minacionalidad.app.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.minacionalidad.app.AppVM
import es.minacionalidad.app.Tela
import es.minacionalidad.app.logica.calcular
import es.minacionalidad.app.logica.eHispano
import es.minacionalidad.app.logica.eIbero
import es.minacionalidad.app.logica.escolherVariante
import es.minacionalidad.app.logica.nomePais
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private data class Requisito(val t: String, val s: String, val ok: Boolean)

// ---------- ASSESSORIA (antiga "Quero ajuda", só com a chave "ajuda" ligada), com teste A/B ----------
@Composable
fun AssessoriaTela(vm: AppVM) {
    val c = calcular(vm.banco, vm.log)
    val nac = vm.perfil.nac
    val ibero = nac.isEmpty() || eIbero(nac)
    val nacNome = if (nac.isNotEmpty()) nomePais(nac, vm.lang) else ""
    val primeiro = vm.perfil.nome.trim().split(" ").firstOrNull().orEmpty()
    val uri = LocalUriHandler.current
    val escopo = rememberCoroutineScope()
    var variante by remember { mutableStateOf<String?>(null) }
    var numero by remember { mutableStateOf("") }
    var wa by remember { mutableStateOf("+34 ") }
    var estado by remember { mutableStateOf("form") }
    var erro by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val cfg = try {
            val arr = vm.sb.select("config_site", "select=key,value") as JSONArray
            (0 until arr.length()).associate { i -> arr.getJSONObject(i).let { it.getString("key") to it.optString("value") } }
        } catch (_: Exception) { emptyMap() }
        numero = cfg["whatsapp_assessoria"].orEmpty()
        val v = escolherVariante(cfg["ajuda_versao"] ?: "teste", numero, vm.sb.sessao?.userId.orEmpty())
        variante = v
        try { vm.sb.rpc("registrar_visita_ajuda", JSONObject().put("p_variante", v)) } catch (_: Exception) {}
    }

    val msg = vm.t("asMsg", "n" to primeiro, "p" to if (nacNome.isNotEmpty()) " ($nacNome)" else "")
    val linkWa = "https://wa.me/${numero.filter { it.isDigit() }}?text=${Uri.encode(msg)}"
    suspend fun registrar(v: String, whatsapp: String) = vm.sb.rpc("contato_assessoria", JSONObject()
        .put("p_variante", v).put("p_nome", vm.perfil.nome.trim()).put("p_whatsapp", whatsapp).put("p_email", vm.email)
        .put("p_nacionalidade", nac).put("p_nota", if (c.temNota) c.nota else JSONObject.NULL).put("p_idioma", vm.lang.codigo))
    val waOk = wa.count { it.isDigit() } >= 9

    fun pedirA() {
        erro = ""
        if (!waOk) { erro = vm.t("asErrWa"); return }
        estado = "enviando"
        escopo.launch {
            try { registrar("a", wa); estado = "ok" } catch (_: Exception) { erro = vm.t("errEnviar"); estado = "form" }
        }
    }
    fun abrirB() {
        escopo.launch { try { registrar("b", "") } catch (_: Exception) {} }
        try { uri.openUri(linkWa) } catch (_: Exception) {}
        estado = "ok"
    }

    val check = buildList {
        add(Requisito(vm.t("chkProva"), if (c.readiness >= 60) vm.t("asProvaOk") else vm.t("asProvaTodo"), c.readiness >= 60))
        if (!(nac.isNotEmpty() && eHispano(nac))) add(Requisito(vm.t("chkDele"), vm.t("asDeleSub"), false))
        add(Requisito(vm.t("chkMorar", "n" to if (ibero) 2 else 10), if (nac.isNotEmpty()) vm.t("asMorarSub", "p" to nacNome) else vm.t("asMorarGeral"), false))
        add(Requisito(vm.t("asDocs") + if (nacNome.isNotEmpty()) " ($nacNome)" else "", vm.t("asDocsSub"), false))
    }

    Pagina {
        BotaoLinha(vm.t("voltar"), { vm.voltar() }, altura = 48.dp)
        Titulo(vm.t("asTitulo"))
        Txt(vm.t("asSub"), 17.sp, cor = Cor.Texto2, altura = 1.55f)
        when {
            variante == null -> Box(Modifier.height(64.dp))
            estado == "ok" && variante == "a" -> Cartao(fundo = Cor.VerdeClaro, espaco = 8.dp) {
                Txt(vm.t("asProntoA", "n" to primeiro), 20.sp, FontWeight.ExtraBold, Cor.Verde)
                Txt(vm.t("asProntoASub", "w" to wa.trim()), 17.sp, cor = Cor.Texto2, altura = 1.5f)
                BotaoLinha(vm.t("voltarEstudar"), { vm.ir(Tela.INICIO) }, borda = Cor.Vinho)
            }
            estado == "ok" -> Cartao(fundo = Cor.VerdeClaro, espaco = 8.dp) {
                Txt(vm.t("asAbrimos"), 20.sp, FontWeight.ExtraBold, Cor.Verde)
                Txt(vm.t("asAbrimosSub"), 17.sp, cor = Cor.Texto2, altura = 1.5f)
                BotaoLinha(vm.t("asTentar"), { try { uri.openUri(linkWa) } catch (_: Exception) {} }, borda = Cor.Vinho)
            }
            variante == "a" -> Cartao(espaco = 14.dp) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cor.Creme).padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Txt(listOf(vm.perfil.nome.trim(), nacNome.ifEmpty { vm.t("asSemNac") }).filter { it.isNotEmpty() }.joinToString(" · "), 17.sp, FontWeight.Bold)
                    if (vm.email.isNotEmpty()) Txt(vm.email, 15.sp, cor = Cor.Texto2)
                }
                CampoTexto(wa, { wa = it }, vm.t("seuWa"), tipo = KeyboardType.Phone)
                Txt(vm.t("asWaDica"), 15.sp, cor = Cor.Texto2, altura = 1.5f)
                if (erro.isNotEmpty()) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Cor.ErroClaro).padding(14.dp)) { Txt(erro, 16.sp, FontWeight.SemiBold, Cor.Erro) }
                Botao(if (estado == "enviando") vm.t("enviando") else vm.t("asChamem"), ::pedirA, Modifier.fillMaxWidth(),
                    if (waOk) Cor.Amarelo else Cor.Linha, if (waOk) Cor.Vinho else Cor.Texto3, altura = 64.dp, size = 19.sp, peso = FontWeight.ExtraBold, ativo = estado != "enviando")
                Txt(vm.t("asAceiteA"), 14.sp, cor = Cor.Texto2, altura = 1.5f, alinhar = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            else -> Cartao(espaco = 14.dp) {
                Txt(vm.t("asTocarB"), 17.sp, cor = Cor.Texto2, altura = 1.5f)
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)).background(Cor.VerdeClaro).padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Txt(msg, 17.sp, cor = Color(0xFF1E3A2A), altura = 1.5f)
                }
                Botao(vm.t("asFalarWa"), ::abrirB, Modifier.fillMaxWidth(), Cor.Verde, Color.White, altura = 64.dp, size = 19.sp, peso = FontWeight.ExtraBold)
                Txt(vm.t("asNadaB"), 14.sp, cor = Cor.Texto2, altura = 1.5f, alinhar = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
        Cartao(espaco = 2.dp) {
            Txt(vm.t("asPede"), 18.sp, FontWeight.ExtraBold)
            Txt(vm.t("asPedeSub"), 15.sp, cor = Cor.Texto2, altura = 1.5f, modifier = Modifier.padding(top = 4.dp))
            check.forEach { x ->
                Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(if (x.ok) Cor.Verde else Color.White)
                            .border(2.dp, if (x.ok) Cor.Verde else Cor.LinhaForte, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { if (x.ok) Txt("✓", 16.sp, FontWeight.ExtraBold, Color.White, altura = 1f) }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Txt(x.t, 17.sp, FontWeight.SemiBold, altura = 1.35f)
                        Txt(x.s, 15.sp, cor = Cor.Texto2, altura = 1.4f)
                    }
                }
                HorizontalDivider(color = Cor.Cinza)
            }
        }
    }
}
