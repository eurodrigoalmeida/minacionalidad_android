@file:OptIn(ExperimentalTextApi::class)

package es.minacionalidad.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import es.minacionalidad.app.R

// Cores da marca (manual Mi Nacionalidad)
object Cor {
    val Vermelho = Color(0xFFED1C2A)
    val Amarelo = Color(0xFFFEBE10)
    val Vinho = Color(0xFF65103B)
    val Creme = Color(0xFFFAF7F2)
    val Branco = Color.White
    val Texto2 = Color(0xFF4A4344)
    val Texto3 = Color(0xFF6E6868)
    val Linha = Color(0xFFE2E0E0)
    val LinhaForte = Color(0xFFB5B1B1)
    val Cinza = Color(0xFFF0EFEF)
    val Verde = Color(0xFF1F8A4C)
    val VerdeClaro = Color(0xFFE3F3E9)
    val Erro = Color(0xFF961B29)
    val ErroClaro = Color(0xFFFBE7E5)
    val AmareloClaro = Color(0xFFFFF4D2)
    val Ouro = Color(0xFF8A6400)
    val RosaClaro = Color(0xFFF2E3EB)
    val RosaTexto = Color(0xFFE7C9D8)
    val ContornoLogin = Color(0xFFE2D6DC)
}

private fun peso(id: Int, w: Int) = Font(id, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

val Inter = FontFamily(peso(R.font.inter, 400), peso(R.font.inter, 500), peso(R.font.inter, 600), peso(R.font.inter, 700), peso(R.font.inter, 800))
val Grotesk = FontFamily(peso(R.font.space_grotesk, 400), peso(R.font.space_grotesk, 500), peso(R.font.space_grotesk, 700))

@Composable
fun TemaMiNacionalidad(conteudo: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Cor.Vermelho, onPrimary = Color.White, secondary = Cor.Vinho, background = Cor.Creme,
            surface = Cor.Creme, onBackground = Cor.Vinho, onSurface = Cor.Vinho,
        ),
        typography = MaterialTheme.typography.copy(
            bodyLarge = TextStyle(fontFamily = Inter, fontSize = 17.sp, color = Cor.Vinho),
        ),
        content = conteudo,
    )
}
