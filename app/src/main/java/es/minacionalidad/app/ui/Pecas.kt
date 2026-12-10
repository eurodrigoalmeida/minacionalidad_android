package es.minacionalidad.app.ui

import androidx.compose.foundation.ScrollState
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.minacionalidad.app.R
import es.minacionalidad.app.logica.SPRITE
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

// ---------- Texto ----------

@Composable
fun Txt(
    texto: String,
    size: TextUnit = 17.sp,
    peso: FontWeight = FontWeight.Normal,
    cor: Color = Cor.Vinho,
    fonte: FontFamily = Inter,
    altura: Float = 1.4f,
    alinhar: TextAlign? = null,
    sublinhado: Boolean = false,
    modifier: Modifier = Modifier,
    maxLinhas: Int = Int.MAX_VALUE,
) {
    Text(
        texto, modifier = modifier, fontSize = size, fontWeight = peso, color = cor, fontFamily = fonte,
        lineHeight = size * altura, textAlign = alinhar, maxLines = maxLinhas,
        textDecoration = if (sublinhado) TextDecoration.Underline else null,
    )
}

@Composable
fun Titulo(texto: String, size: TextUnit = 30.sp, cor: Color = Cor.Vinho, modifier: Modifier = Modifier) =
    Txt(texto, size, FontWeight.Bold, cor, Grotesk, 1.15f, modifier = modifier)

// ---------- Marca ----------

private val FAIXAS = listOf(
    "M14 41H57C66.5 41 66.5 31 76 31H106V43H76C66.5 43 66.5 53 57 53H14Z" to Cor.Vermelho,
    "M14 53H57C66.5 53 66.5 43 76 43H106V67H76C66.5 67 66.5 77 57 77H14Z" to Cor.Amarelo,
    "M14 77H57C66.5 77 66.5 67 76 67H106V79H76C66.5 79 66.5 89 57 89H14Z" to Cor.Vermelho,
).map { (d, c) -> PathParser().parsePathString(d).toPath() to c }

/** Símbolo da marca: a bandeira em degrau. Sempre sobre fundo claro. */
@Composable
fun Bandeira(h: Dp) {
    Canvas(Modifier.width(h * 104f / 76f).height(h)) {
        val k = size.height / 76f
        scale(k, k, pivot = Offset.Zero) { translate(-8f, -22f) { FAIXAS.forEach { (p, c) -> drawPath(p, c) } } }
    }
}

/** Ícone: a bandeira dentro do quadrado branco (para fundo amarelo ou vermelho). */
@Composable
fun IconeQuadrado(s: Dp) {
    Box(Modifier.size(s).clip(RoundedCornerShape(s * 0.225f)).background(Color.White), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(s)) {
            val k = size.width / 120f * 0.95f
            val off = (size.width - 120f * k) / 2f
            translate(off, off) { scale(k, k, pivot = Offset.Zero) { FAIXAS.forEach { (p, c) -> drawPath(p, c) } } }
        }
    }
}

/** Nome numa cor só. Com a chave "assinatura" ligada no painel, mostra "by HolaNomad" embaixo, à direita. */
@Composable
fun NomeMarca(size: TextUnit, cor: Color = Cor.Vermelho, assinatura: Boolean = false) {
    // A assinatura fica pendurada embaixo, à direita, sem ocupar altura: o nome não sai do lugar
    // (fica centrado com a bandeira, igual a quando a chave está desligada).
    androidx.compose.ui.layout.Layout(content = {
        Txt("Mi Nacionalidad", size, FontWeight.Medium, cor, Grotesk, 1f, maxLinhas = 1)
        if (assinatura) Txt("by HolaNomad", (size.value * 0.42f).coerceAtLeast(11f).sp, FontWeight.Medium, if (cor == Color.White) Color(0xFFF2B8CF) else Cor.Vinho, Grotesk, 1.1f, maxLinhas = 1)
    }) { medidas, c ->
        val livre = c.copy(minWidth = 0, minHeight = 0)
        val nome = medidas[0].measure(livre)
        val by = medidas.getOrNull(1)?.measure(livre.copy(maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
        val w = maxOf(nome.width, by?.width ?: 0)
        layout(w, nome.height) {
            nome.place(w - nome.width, 0)
            by?.place(w - by.width, nome.height + (size.toPx() * 0.12f).toInt())
        }
    }
}

@Composable
fun Logo(h: Dp, size: TextUnit, cor: Color = Cor.Vermelho, quadrado: Boolean = false, assinatura: Boolean = false) {
    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = "Mi Nacionalidad" }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (quadrado) 10.dp else 8.dp)) {
        if (quadrado) IconeQuadrado(h) else Bandeira(h)
        NomeMarca(size, cor, assinatura)
    }
}

// ---------- Ícones de traço (mesmos desenhos do site, viewBox 24) ----------

object Ico {
    const val FOGO = "M8.5 14.5A2.5 2.5 0 0 0 11 12c0-1.38-.5-2-1-3-1.072-2.143-.224-4.054 2-6 .5 2.5 2 4.9 4 6.5 2 1.6 3 3.5 3 5.5a7 7 0 1 1-14 0c0-1.153.433-2.294 1-3a2.5 2.5 0 0 0 2.5 2.5z"
    const val LIVRO = "M4 5a2 2 0 0 1 2-2h13v16H6a2 2 0 0 0-2 2z M4 19V5"
    const val RELOGIO = "M4 13a8 8 0 1 0 16 0a8 8 0 1 0 -16 0 M12 9v4l2 2M9 2h6"
    const val ALERTA = "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0 M12 7v6M12 17h0"
    const val GRADE = "M4 3h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1z M15 3h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1z M4 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1z M15 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1z"
    const val CALENDARIO = "M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2z M3 10h18M8 3v4M16 3v4"
    const val WHATSAPP = "M3 21l1.6-4.8A8.5 8.5 0 1 1 8 19.6z"
    const val SOM = "M11 5 6 9H3v6h3l5 4z M15.5 8.5a5 5 0 0 1 0 7M18.5 5.5a9 9 0 0 1 0 13"
    const val LAMPADA = "M9 18h6M10 22h4M12 2a7 7 0 0 0-4 12.7V17h8v-2.3A7 7 0 0 0 12 2z"
    const val ESCUDO = "M12 3l7 3v6c0 4-3 7-7 9-4-2-7-5-7-9V6z M9 12l2 2 4-4"
    const val EMAIL = "M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2z M3 7l9 6 9-6"
    const val BUSCA = "M4 11a7 7 0 1 0 14 0a7 7 0 1 0 -14 0 m16 9-3.5-3.5"
    val ASSUNTO = mapOf(
        1 to Triple("M3 21h18M5 21V10M9 21V10M15 21V10M19 21V10M2 10l10-6 10 6z", Color(0xFFF2E3EB), Color(0xFF65103B)),
        2 to Triple("M12 3v18M5 7h14M5 7l-3 7a4 4 0 0 0 6 0zM19 7l-3 7a4 4 0 0 0 6 0zM8 21h8", Color(0xFFE3F3E9), Color(0xFF1F8A4C)),
        3 to Triple("M9 4 3 6v14l6-2 6 2 6-2V4l-6 2zM9 4v14M15 6v14", Color(0xFFFDE3E5), Color(0xFFC4121F)),
        4 to Triple("M12 3a9 9 0 1 0 0 18c1 0 1.5-.8 1.5-1.6 0-1-.8-1.4-.8-2.3 0-.9.7-1.6 1.6-1.6H17a4 4 0 0 0 4-4C21 6.6 17 3 12 3zM7.5 11.5h0M10 7.5h0M14.5 7.5h0", Color(0xFFFFF1C7), Color(0xFF8A6400)),
        5 to Triple("M3 11 12 4l9 7M5 10v10h14V10M10 20v-5h4v5", Color(0xFFE6EEF8), Color(0xFF1E4F8F)),
    )
}

private val cachePaths = HashMap<String, androidx.compose.ui.graphics.Path>()

@Composable
fun Icone(d: String, cor: Color, tamanho: Dp, traco: Float = 2f) {
    val path = remember(d) { cachePaths.getOrPut(d) { PathParser().parsePathString(d).toPath() } }
    Canvas(Modifier.size(tamanho)) {
        val k = size.width / 24f
        scale(k, k, pivot = Offset.Zero) { drawPath(path, cor, style = Stroke(traco, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    }
}

@Composable
fun IconeAssunto(n: Int, s: Dp = 44.dp, i: Dp = 22.dp) {
    val (d, bg, cor) = Ico.ASSUNTO[n] ?: Ico.ASSUNTO.getValue(1)
    Box(Modifier.size(s).clip(RoundedCornerShape(s * 0.32f)).background(bg), contentAlignment = Alignment.Center) { Icone(d, cor, i) }
}

@Composable
fun IconeGoogle(s: Dp = 22.dp) {
    val partes = remember {
        listOf(
            "M22 12.2c0-.7-.1-1.4-.2-2H12v3.8h5.6a4.8 4.8 0 0 1-2.1 3.1v2.6h3.4c2-1.8 3.1-4.5 3.1-7.5z" to Color(0xFF4285F4),
            "M12 22c2.8 0 5.2-.9 6.9-2.5l-3.4-2.6c-.9.6-2.1 1-3.5 1-2.7 0-5-1.8-5.8-4.3H2.7v2.7A10 10 0 0 0 12 22z" to Color(0xFF34A853),
            "M6.2 13.6a6 6 0 0 1 0-3.8V7.1H2.7a10 10 0 0 0 0 9.2z" to Color(0xFFFBBC05),
            "M12 6c1.5 0 2.9.5 4 1.5l3-3A10 10 0 0 0 2.7 7.1l3.5 2.7C7 7.8 9.3 6 12 6z" to Color(0xFFEA4335),
        ).map { (d, c) -> PathParser().parsePathString(d).toPath() to c }
    }
    Canvas(Modifier.size(s)) {
        val k = size.width / 24f
        scale(k, k, pivot = Offset.Zero) { partes.forEach { (p, c) -> drawPath(p, c) } }
    }
}

// ---------- Bandeira do país (sprite do site, 16 por linha, 48 px cada) ----------

@Composable
fun BandeiraPais(code: String, s: Dp = 32.dp) {
    val img = ImageBitmap.imageResource(R.drawable.bandeiras)
    val i = SPRITE.indexOf(code)
    Canvas(Modifier.size(s).clip(CircleShape).border(1.dp, Color(0x14000000), CircleShape)) {
        if (i >= 0) {
            val cel = img.width / 16
            drawImage(img, IntOffset((i % 16) * cel, (i / 16) * cel), IntSize(cel, cel), dstSize = IntSize(size.width.toInt(), size.height.toInt()))
        }
    }
}

// ---------- Pessoa ----------

private val fotos = HashMap<String, ImageBitmap?>()

/** Foto do Google quando houver; senão, a inicial do nome. */
@Composable
fun Avatar(foto: String, nome: String, s: Dp, fundo: Color = Cor.Vinho, cor: Color = Color.White) {
    var img by remember(foto) { mutableStateOf(fotos[foto]) }
    LaunchedEffect(foto) {
        if (foto.isNotEmpty() && !fotos.containsKey(foto)) {
            img = withContext(Dispatchers.IO) {
                try { URL(foto).openStream().use { BitmapFactory.decodeStream(it)?.asImageBitmap() } } catch (_: Exception) { null }
            }
            fotos[foto] = img
        }
    }
    val m = Modifier.size(s).clip(CircleShape)
    val b = img
    if (b != null) Image(b, null, m, contentScale = ContentScale.Crop)
    else Box(m.background(fundo), contentAlignment = Alignment.Center) {
        Txt(nome.trim().firstOrNull()?.uppercase() ?: "V", (s.value * 0.42f).sp, FontWeight.Bold, cor, Grotesk, 1f)
    }
}

// ---------- Botões e cartões ----------

@Composable
fun Botao(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fundo: Color = Cor.Vermelho,
    cor: Color = Color.White,
    borda: Color? = null,
    bordaLargura: Dp = 2.dp,
    altura: Dp = 56.dp,
    raio: Dp = 16.dp,
    size: TextUnit = 18.sp,
    peso: FontWeight = FontWeight.Bold,
    ativo: Boolean = true,
    icone: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(raio)
    Row(
        modifier
            .heightIn(min = altura)
            .clip(shape)
            .background(if (ativo) fundo else Cor.Linha)
            .then(if (borda != null && ativo) Modifier.border(BorderStroke(bordaLargura, borda), shape) else Modifier)
            .clickable(enabled = ativo, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        icone?.invoke()
        Txt(texto, size, peso, if (ativo) cor else Cor.Texto3, alinhar = TextAlign.Center, altura = 1.25f)
    }
}

/** Botão branco com contorno cinza (Voltar, Sair, etc.). */
@Composable
fun BotaoLinha(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, cor: Color = Cor.Vinho, borda: Color = Cor.LinhaForte, altura: Dp = 52.dp, peso: FontWeight = FontWeight.SemiBold) =
    Botao(texto, onClick, modifier, Color.White, cor, borda, 1.dp, altura, 14.dp, 17.sp, peso)

@Composable
fun Cartao(
    modifier: Modifier = Modifier,
    fundo: Color = Color.White,
    raio: Dp = 20.dp,
    padding: PaddingValues = PaddingValues(18.dp),
    borda: Color? = null,
    onClick: (() -> Unit)? = null,
    espaco: Dp = 12.dp,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(raio)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fundo)
            .then(if (borda != null) Modifier.border(2.dp, borda, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(espaco),
        content = conteudo,
    )
}

@Composable
fun LinhaCartao(modifier: Modifier = Modifier, fundo: Color = Color.White, borda: Color? = null, onClick: (() -> Unit)? = null, conteudo: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(fundo)
            .then(if (borda != null) Modifier.border(2.dp, borda, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = conteudo,
    )
}

@Composable
fun Barra(frac: Float, cor: Color = Cor.Vinho, fundo: Color = Cor.Cinza, altura: Dp = 10.dp, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(altura).clip(CircleShape).background(fundo)) {
        Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).height(altura).clip(CircleShape).background(cor))
    }
}

@Composable
fun Pilula(texto: String, fundo: Color, cor: Color, size: TextUnit = 14.sp) {
    Box(Modifier.clip(CircleShape).background(fundo).padding(horizontal = 10.dp, vertical = 4.dp)) { Txt(texto, size, FontWeight.Bold, cor, altura = 1.2f, maxLinhas = 1) }
}

/** Página que rola, com o espaçamento padrão do celular (V7). */
@Composable
fun Pagina(rolagem: ScrollState? = null, conteudo: @Composable ColumnScope.() -> Unit) {
    Column(
        // Barra de status fora da rolagem: o conteúdo não passa por baixo da hora/bateria
        Modifier.fillMaxSize().background(Cor.Creme).statusBarsPadding().verticalScroll(rolagem ?: rememberScrollState())
            .navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = conteudo,
    )
}
