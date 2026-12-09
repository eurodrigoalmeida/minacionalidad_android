package es.minacionalidad.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import es.minacionalidad.app.AppVM
import es.minacionalidad.app.logica.Lang
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Guia do primeiro acesso (o mesmo do site, web/src/Tour.tsx): destaca cada parte do Início
 * e explica em uma frase. Passo de função desligada no painel não aparece.
 */

/** Onde fica cada parte da tela que o guia destaca (em coordenadas da janela). */
class AlvosGuia { val mapa = mutableStateMapOf<String, Rect>() }

val LocalAlvosGuia = staticCompositionLocalOf<AlvosGuia?> { null }

/** Marca um elemento para o guia poder destacar. */
fun Modifier.alvoGuia(nome: String): Modifier = composed {
    val alvos = LocalAlvosGuia.current
    if (alvos == null) this else onGloballyPositioned { alvos.mapa[nome] = Rect(it.positionInRoot(), it.size.toSize()) }
}

private typealias Textos = Map<Lang, String>
private fun tx(pt: String, en: String, es: String): Textos = mapOf(Lang.PT to pt, Lang.EN to en, Lang.ES to es)

private class Passo(val alvo: String?, val flag: String?, val titulo: Textos, val texto: (on: (String) -> Boolean) -> Textos)

private val PASSOS = listOf(
    Passo(null, null, tx("Bem-vindo à Mi Nacionalidad", "Welcome to Mi Nacionalidad", "Bienvenido a Mi Nacionalidad")) {
        tx("Em menos de um minuto te mostro onde fica cada coisa. Você pode pular quando quiser.", "In under a minute I will show you around. You can skip anytime.", "En menos de un minuto te enseño dónde está cada cosa. Puedes saltarlo cuando quieras.")
    },
    Passo("estudar", "estudar", tx("Meta de hoje", "Today’s goal", "Meta de hoy")) {
        tx("Aqui você vê quantas perguntas fez hoje. Toque em Continuar estudando: são 10 perguntas por vez, escolhidas onde você mais precisa.",
            "See how many questions you did today. Tap Keep studying: 10 questions at a time, picked where you need them most.",
            "Aquí ves cuántas preguntas hiciste hoy. Toca Seguir estudiando: son 10 preguntas cada vez, elegidas donde más lo necesitas.")
    },
    Passo("prova", "prova", tx("Prova de treino", "Practice exam", "Examen de práctica")) {
        tx("25 perguntas em 45 minutos, igualzinho à prova do Instituto Cervantes.", "25 questions in 45 minutes, just like the real exam.", "25 preguntas en 45 minutos, igual que el examen real.")
    },
    Passo("nota", null, tx("Sua nota", "Your score", "Tu nota")) { on ->
        if (on("prova")) tx("É a nota da sua última prova de treino. Para passar, são 15 de 25. Fez outra prova, a nota atualiza.", "It is the score of your last practice test. You pass with 15 out of 25. Take another test to update it.", "Es la nota de tu último examen de práctica. Se aprueba con 15 de 25. Haz otro examen para actualizarla.")
        else tx("É a nota que você tiraria hoje, pelo que já respondeu. Para passar, são 15 de 25. Quanto mais você responde, mais certa ela fica.", "It is the score you would get today, based on your answers. You pass with 15 out of 25. The more you answer, the more accurate it gets.", "Es la nota que sacarías hoy, según lo que ya respondiste. Se aprueba con 15 de 25. Cuanto más respondes, más precisa es.")
    },
    Passo("assuntos", "assuntos", tx("Por assunto", "By topic", "Por tema")) {
        tx("As 300 perguntas divididas nos 5 assuntos da prova. Treine o que estiver mais fraco.", "All 300 questions split into the 5 exam topics. Train your weakest one.", "Las 300 preguntas en los 5 temas del examen. Entrena el más flojo.")
    },
    Passo("erros", "erros", tx("Meus erros", "My mistakes", "Mis errores")) {
        tx("Toda pergunta que você errar vem para cá até você acertar.", "Every question you miss lands here until you get it right.", "Cada pregunta que falles llega aquí hasta que la aciertes.")
    },
    Passo("ajuda", "ajuda", tx("Ajuda com a nacionalidade", "Help with citizenship", "Ayuda con la nacionalidad")) {
        tx("A prova é só uma parte. Se quiser ajuda com o processo todo, é por aqui.", "The exam is just one step. If you want help with the whole process, start here.", "El examen es solo una parte. Si quieres ayuda con todo el proceso, es por aquí.")
    },
    Passo("conta", null, tx("Sua conta", "Your account", "Tu cuenta")) {
        tx("Toque na sua foto para mudar o idioma, colocar a data da prova e ver o guia de novo.", "Tap your photo to change the language, set your exam date and see this guide again.", "Toca tu foto para cambiar el idioma, poner la fecha del examen y ver esta guía otra vez.")
    },
    Passo(null, null, tx("Tudo pronto", "All set", "Todo listo")) { on ->
        when {
            on("estudar") -> tx("Comece pelo Continuar estudando. Uns minutos por dia já fazem a nota subir.", "Start with Keep studying. A few minutes a day moves your score.", "Empieza por Seguir estudiando. Unos minutos al día ya suben la nota.")
            on("prova") -> tx("Comece pela prova de treino para ver sua nota. Uns minutos por dia já fazem ela subir.", "Start with a practice exam to see your score. A few minutes a day moves it up.", "Empieza por un examen de práctica para ver tu nota. Unos minutos al día ya la suben.")
            else -> tx("Uns minutos por dia já fazem a nota subir.", "A few minutes a day moves your score.", "Unos minutos al día ya suben la nota.")
        }
    },
)

private val BOTOES = mapOf(
    Lang.PT to listOf("Próximo", "Voltar", "Pular guia", "Começar", "de"),
    Lang.EN to listOf("Next", "Back", "Skip", "Start", "of"),
    Lang.ES to listOf("Siguiente", "Atrás", "Saltar", "Empezar", "de"),
)

@Composable
fun Guia(vm: AppVM, alvos: AlvosGuia, rolagem: ScrollState) {
    val on: (String) -> Boolean = vm::ligado
    // Só passos de função ligada e cujo alvo está na tela
    val passos = remember { PASSOS.filter { (it.flag == null || on(it.flag)) && (it.alvo == null || alvos.mapa.containsKey(it.alvo)) } }
    if (passos.isEmpty()) return
    var i by remember { mutableIntStateOf(0) }
    val p = passos[min(i, passos.size - 1)]
    val ultimo = i == passos.size - 1
    val b = BOTOES[vm.lang] ?: BOTOES.getValue(Lang.PT)
    val dens = LocalDensity.current
    var origem by remember { mutableStateOf(Offset.Zero) }
    var cartaoH by remember { mutableIntStateOf(0) }

    BackHandler { vm.fecharGuia() }

    BoxWithConstraints(
        Modifier.fillMaxSize()
            .onGloballyPositioned { origem = it.positionInRoot() }
            // Segura os toques: a tela de trás não reage enquanto o guia está aberto
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        val w = with(dens) { maxWidth.toPx() }
        val h = with(dens) { maxHeight.toPx() }
        val bruto = p.alvo?.let { alvos.mapa[it] }?.translate(-origem)

        // Rola até o alvo quando ele está escondido em cima ou embaixo
        LaunchedEffect(i) {
            val r = p.alvo?.let { alvos.mapa[it] }?.translate(-origem) ?: return@LaunchedEffect
            val topo = with(dens) { 80.dp.toPx() }
            val fundo = h - with(dens) { 260.dp.toPx() }
            if (r.top < topo || r.bottom > fundo) rolagem.animateScrollBy(r.center.y - h / 2.4f)
        }

        val folga = with(dens) { 8.dp.toPx() }
        val alvoRect = bruto?.let { Rect(max(4f, it.left - folga), max(4f, it.top - folga), min(w - 4f, it.right + folga), min(h - 4f, it.bottom + folga)) }
        val anim by animateRectAsState(alvoRect ?: Rect(w / 2, h / 2, w / 2, h / 2), label = "guia")

        Canvas(Modifier.fillMaxSize()) {
            val escuro = Color(0x9E230816)
            if (alvoRect == null) drawRect(escuro)
            else {
                val raio = 16.dp.toPx()
                val furo = RoundRect(anim, CornerRadius(raio, raio))
                drawPath(Path().apply { fillType = PathFillType.EvenOdd; addRect(Rect(Offset.Zero, size)); addRoundRect(furo) }, escuro)
                drawPath(Path().apply { addRoundRect(furo) }, Cor.Amarelo, style = Stroke(3.dp.toPx()))
            }
        }

        // Cartão embaixo ou em cima do destaque; sem destaque, no meio
        val margem = with(dens) { 16.dp.toPx() }
        val y = when {
            alvoRect == null -> (h - cartaoH) / 2
            h - alvoRect.bottom > cartaoH + 2 * margem || alvoRect.top < cartaoH + 2 * margem -> min(h - cartaoH - margem, alvoRect.bottom + 12f + folga)
            else -> alvoRect.top - 12f - folga - cartaoH
        }
        Box(Modifier.fillMaxWidth().offset { IntOffset(0, y.roundToInt()) }, contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.padding(horizontal = 16.dp).widthIn(max = 380.dp).fillMaxWidth()
                    .onSizeChanged { cartaoH = it.height }
                    .shadow(18.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(Color.White).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Txt("${i + 1} ${b[4]} ${passos.size}", 13.sp, FontWeight.Bold, Cor.Texto2)
                Titulo(p.titulo[vm.lang] ?: p.titulo.getValue(Lang.PT), 22.sp)
                Txt(p.texto(on).let { it[vm.lang] ?: it.getValue(Lang.PT) }, 16.sp, cor = Color(0xFF2B2526), altura = 1.5f)
                Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    passos.indices.forEach { k -> Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if (k <= i) Cor.Vermelho else Cor.Cinza)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!ultimo) Txt(b[2], 15.sp, FontWeight.SemiBold, Cor.Texto2, sublinhado = true,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { vm.fecharGuia() }.padding(vertical = 10.dp, horizontal = 4.dp))
                    Spacer(Modifier.weight(1f))
                    if (i > 0) BotaoLinha(b[1], { i -= 1 }, altura = 44.dp)
                    Botao(if (ultimo) b[3] else b[0], { if (ultimo) vm.fecharGuia() else i += 1 }, altura = 44.dp, size = 15.sp)
                }
            }
        }
    }
}
