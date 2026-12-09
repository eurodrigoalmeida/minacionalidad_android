package es.minacionalidad.app.ui

import androidx.compose.ui.graphics.Brush
import es.minacionalidad.app.logica.REGRAS_SENHA
import es.minacionalidad.app.logica.senhaForte
import androidx.compose.ui.layout.layout
import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import es.minacionalidad.app.AppVM
import es.minacionalidad.app.R
import es.minacionalidad.app.data.LoginCancelado
import es.minacionalidad.app.data.LoginGoogle
import es.minacionalidad.app.data.SemInternet
import es.minacionalidad.app.data.SupabaseErro
import es.minacionalidad.app.logica.Lang
import es.minacionalidad.app.logica.capitalizar
import es.minacionalidad.app.logica.listaPaises
import es.minacionalidad.app.logica.nomePais
import kotlinx.coroutines.launch

/** Boas-vindas e login (V7, Android): foto, Google + e-mail. Sem Apple e sem "começar sem cadastro". */
@Composable
fun Login(vm: AppVM) {
    var comEmail by remember { mutableStateOf(false) }
    var ocupado by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()

    fun google() {
        val act = ctx as? Activity ?: return
        if (ocupado) return
        ocupado = true
        escopo.launch {
            try {
                val (token, nonce) = LoginGoogle.pedirToken(act)
                vm.sb.entrarComGoogle(token, nonce)
                vm.aoEntrar()
            } catch (_: LoginCancelado) {
            } catch (e: SemInternet) {
                vm.avisar(vm.t("semInternet"))
            } catch (e: Exception) {
                android.util.Log.w("MiNacionalidad", "login google", e)
                vm.avisar(vm.t("erroGoogle"))
            } finally { ocupado = false }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Cor.Creme)) {
        val alturaFoto = (maxHeight * 0.56f).coerceIn(220.dp, 520.dp)
        val altTela = maxHeight
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
            Box(Modifier.fillMaxWidth().height(if (comEmail) alturaFoto * 0.45f else alturaFoto)) {
                Image(painterResource(R.drawable.foto_login), vm.t("fotoCasal"), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                // Sombra para cima: escurece a base da foto logo acima do painel (que sobe 24 dp)
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(56.dp).background(
                        Brush.verticalGradient(0f to Color.Transparent, 0.57f to Color(0x66000000), 1f to Color(0x66000000)),
                    ),
                )
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.shadow(6.dp, CircleShape).clip(CircleShape).background(Cor.Amarelo).padding(horizontal = 15.dp, vertical = 9.dp)) {
                        Txt(vm.t("tx_pill"), 16.sp, FontWeight.ExtraBold, Cor.Vinho, altura = 1.1f)
                    }
                    Spacer(Modifier.weight(1f))
                    SeletorIdioma(vm)
                }
            }
            val sobe = 24.dp
            val alturaPainel = altTela - (if (comEmail) alturaFoto * 0.45f else alturaFoto) + sobe
            Column(
                Modifier
                    // Sobe 24 dp sobre a foto sem deixar buraco embaixo
                    .layout { m, c ->
                        val p = m.measure(c)
                        val d = sobe.roundToPx()
                        layout(p.width, (p.height - d).coerceAtLeast(0)) { p.place(0, -d) }
                    }
                    .fillMaxWidth()
                    .heightIn(min = alturaPainel)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(Cor.Creme)
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.padding(bottom = 12.dp)) { Logo(29.dp, 24.sp, assinatura = vm.ligado("assinatura")) }
                Text(
                    buildAnnotatedString {
                        append(vm.t("loginT1").trim()); append("\n")
                        withStyle(SpanStyle(color = Cor.Vermelho)) { append(vm.t("loginT2")) }
                    },
                    fontFamily = Grotesk, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 32.sp, color = Cor.Vinho, textAlign = TextAlign.Center,
                )
                Txt(vm.t("loginSub"), 16.sp, cor = Cor.Texto2, alinhar = TextAlign.Center, modifier = Modifier.padding(bottom = 4.dp))
                if (!comEmail) {
                    if (vm.ligado("login_google")) {
                        Botao(vm.t("tx_google"), ::google, Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(16.dp), ambientColor = Cor.Vermelho, spotColor = Cor.Vermelho), altura = 56.dp, ativo = !ocupado, icone = {
                            Box(Modifier.size(32.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { IconeGoogle(22.dp) }
                        })
                    }
                    Botao(vm.t("contEmail"), { comEmail = true }, Modifier.fillMaxWidth(), Color.White, Cor.Vinho, Cor.ContornoLogin, altura = 56.dp, icone = { Icone(Ico.EMAIL, Cor.Vinho, 22.dp) })
                } else {
                    FormEmail(vm, Modifier.fillMaxWidth())
                    Txt(vm.t("voltar"), 16.sp, FontWeight.SemiBold, sublinhado = true, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { comEmail = false }.padding(12.dp))
                }
                Txt(vm.t("tx_disclaimer"), 14.sp, cor = Cor.Texto3, alinhar = TextAlign.Center, altura = 1.45f, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
fun SeletorIdioma(vm: AppVM) {
    Row(Modifier.shadow(6.dp, CircleShape).clip(CircleShape).background(Color.White).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Lang.entries.forEach { l ->
            val on = vm.lang == l
            Box(
                Modifier.heightIn(min = 36.dp).widthIn(min = 46.dp).clip(CircleShape).background(if (on) Cor.Vermelho else Color.Transparent)
                    .clickable(role = Role.Button) { vm.mudarLang(l) }.padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) { Txt(l.codigo.uppercase(), 14.sp, FontWeight.Bold, if (on) Color.White else Cor.Vermelho, altura = 1f) }
        }
    }
}

@Composable
fun CampoTexto(
    valor: String,
    mudar: (String) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    dica: String = "",
    tipo: KeyboardType = KeyboardType.Text,
    maiusculas: KeyboardCapitalization = KeyboardCapitalization.None,
    senha: Boolean = false,
    fim: (@Composable () -> Unit)? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (rotulo.isNotEmpty()) Txt(rotulo, 17.sp, FontWeight.Bold)
        OutlinedTextField(
            valor, mudar, Modifier.fillMaxWidth().heightIn(min = 56.dp),
            placeholder = { Txt(dica, 18.sp, cor = Cor.Texto3) },
            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Inter, fontSize = 18.sp, color = Cor.Vinho),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(capitalization = maiusculas, keyboardType = tipo, imeAction = ImeAction.Next),
            visualTransformation = if (senha) PasswordVisualTransformation() else VisualTransformation.None,
            trailingIcon = fim,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Cor.Vinho, unfocusedBorderColor = Cor.LinhaForte, focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White, cursorColor = Cor.Vinho,
            ),
        )
    }
}

/** Criar conta ou entrar com e-mail e senha (igual ao EmailForm do site). */
@Composable
fun FormEmail(vm: AppVM, modifier: Modifier = Modifier) {
    var aba by remember { mutableStateOf("criar") }
    var email by remember { mutableStateOf("") }
    var senha by remember { mutableStateOf("") }
    var confirma by remember { mutableStateOf("") }
    var ver by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf("") }
    var enviando by remember { mutableStateOf(false) }
    val escopo = rememberCoroutineScope()

    fun enviar() {
        erro = ""
        val em = email.trim().lowercase()
        if (!Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$").matches(em)) { erro = vm.t("errEmail"); return }
        if (aba == "criar") {
            if (!senhaForte(senha)) { erro = vm.t("errSenha"); return }
            if (confirma != senha) { erro = vm.t("errConfirma"); return }
        } else if (senha.isEmpty()) { erro = vm.t("errLogin"); return }
        enviando = true
        escopo.launch {
            try {
                if (aba == "criar") vm.sb.criarContaEmail(em, senha) else vm.sb.entrarComEmail(em, senha)
                vm.aoEntrar()
            } catch (e: SemInternet) {
                erro = vm.t("semInternet")
            } catch (e: SupabaseErro) {
                erro = vm.t(
                    when {
                        e.status == 409 || e.codigo == "exists" -> "errExiste"
                        e.codigo == "email" -> "errEmail"
                        e.codigo == "password" -> "errSenha"
                        e.status == 400 && e.codigo in setOf("invalid_credentials", "invalid_grant") -> "errLogin"
                        aba == "entrar" && e.status in 400..499 -> "errLogin"
                        else -> "errServidor"
                    }
                )
            } catch (e: Exception) {
                erro = vm.t("errServidor")
            } finally { enviando = false }
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Cor.Cinza).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("criar" to vm.t("criarConta"), "entrar" to vm.t("jaTenhoConta")).forEach { (k, rot) ->
                val on = aba == k
                Box(
                    Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(9.dp)).background(if (on) Color.White else Color.Transparent)
                        .clickable(role = Role.Tab) { aba = k; erro = "" },
                    contentAlignment = Alignment.Center,
                ) { Txt(rot, 15.sp, FontWeight.Bold, alinhar = TextAlign.Center) }
            }
        }
        CampoTexto(email, { email = it }, vm.t("email"), dica = vm.t("emailPh"), tipo = KeyboardType.Email)
        CampoTexto(senha, { senha = it }, vm.t("senha"), dica = if (aba == "criar") vm.t("senhaPhNova") else vm.t("senhaPh"), tipo = KeyboardType.Password, senha = !ver, fim = {
            Txt(if (ver) vm.t("esconder") else vm.t("mostrar"), 14.sp, FontWeight.SemiBold, modifier = Modifier.padding(end = 6.dp).clip(RoundedCornerShape(8.dp)).background(Cor.Cinza).clickable { ver = !ver }.padding(horizontal = 12.dp, vertical = 8.dp))
        })
        if (aba == "criar") {
            CampoTexto(confirma, { confirma = it }, vm.t("confirmarSenha"), dica = vm.t("confirmarPh"), tipo = KeyboardType.Password, senha = !ver)
            Requisitos(vm, senha, confirma)
        }
        if (erro.isNotEmpty()) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Cor.ErroClaro).padding(14.dp)) { Txt(erro, 16.sp, FontWeight.SemiBold, Cor.Erro) }
        Botao(
            if (enviando) vm.t("umMomento") else if (aba == "criar") vm.t("criarMinhaConta") else vm.t("entrar"),
            ::enviar, Modifier.fillMaxWidth(), ativo = !enviando,
        )
        if (aba == "entrar") Txt(vm.t("esqueceu"), 14.sp, cor = Cor.Texto2, alinhar = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** Lista que vai se marcando enquanto a pessoa digita (igual ao Requisitos do site, Senha.tsx). */
@Composable
private fun Requisitos(vm: AppVM, senha: String, confirma: String) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFF7F5F5)).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Txt(vm.t("reqTitulo"), 14.sp, FontWeight.Bold, Color(0xFF4A4344))
        REGRAS_SENHA.forEach { (k, ok) -> ItemReq(ok(senha), vm.t(k)) }
        val iguais = confirma.isNotEmpty() && confirma == senha
        ItemReq(iguais, vm.t(if (confirma.isNotEmpty() && !iguais) "senhasDiferentes" else "senhasIguais"))
    }
}

@Composable
private fun ItemReq(ok: Boolean, texto: String) {
    val verde = Color(0xFF1E7A3C)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier.size(22.dp).clip(CircleShape)
                .background(if (ok) verde else Color.Transparent)
                .border(if (ok) 0.dp else 2.dp, if (ok) verde else Color(0xFFB5B1B1), CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (ok) Txt("✓", 13.sp, FontWeight.Bold, Color.White) }
        Txt(texto, 15.sp, if (ok) FontWeight.Bold else FontWeight.Medium, if (ok) verde else Color(0xFF6E6868))
    }
}

/** "Falta pouco!": nome e nacionalidade, logo depois do primeiro login. */
@Composable
fun Dados(vm: AppVM, pronto: () -> Unit) {
    var nome by remember { mutableStateOf(vm.perfil.nome) }
    var nac by remember { mutableStateOf(vm.perfil.nac) }
    var busca by remember { mutableStateOf("") }
    val paises = remember(busca, vm.lang) { listaPaises(vm.lang, busca) }
    val ok = nome.trim().length > 1 && nac.isNotEmpty()

    Column(Modifier.fillMaxSize().background(Cor.Creme).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Txt(vm.t("passoDe"), 15.sp, FontWeight.Bold, Cor.Texto2)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(2) { Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(Cor.Vermelho)) }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Titulo(vm.t("tx_dTitle"))
                Txt(vm.t("tx_dSub"), 17.sp, cor = Cor.Texto2, altura = 1.5f)
            }
            CampoTexto(nome, { nome = capitalizar(it) }, vm.t("tx_dNome"), dica = vm.t("tx_dNomePh"), maiusculas = KeyboardCapitalization.Words)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Txt(vm.t("tx_dNac"), 17.sp, FontWeight.Bold)
                if (nac.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cor.VerdeClaro).border(2.dp, Cor.Verde, RoundedCornerShape(14.dp)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BandeiraPais(nac)
                        Txt(nomePais(nac, vm.lang), 18.sp, FontWeight.Bold, modifier = Modifier.weight(1f))
                        BotaoLinha(vm.t("tx_dTrocar"), { nac = "" }, altura = 40.dp)
                    }
                } else {
                    CampoTexto(busca, { busca = it }, "", dica = vm.t("tx_dBusca"), fim = null)
                    Box(Modifier.fillMaxWidth().height(330.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)) {
                        if (paises.isEmpty()) Txt(vm.t("tx_dNada"), 16.sp, cor = Cor.Texto2, modifier = Modifier.padding(16.dp))
                        LazyColumn {
                            items(paises, key = { it.code }) { p ->
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { nac = p.code; busca = "" }.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) { BandeiraPais(p.code); Txt(p.nome, 18.sp) }
                                HorizontalDivider(color = Cor.Cinza)
                            }
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(Cor.Creme)) {
            HorizontalDivider(color = Cor.Linha)
            Botao(vm.t("tx_dBotao"), {
                if (ok) { vm.salvarPerfil(nome = nome.trim(), nac = nac); pronto() }
            }, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), altura = 60.dp, ativo = ok)
        }
    }
}
