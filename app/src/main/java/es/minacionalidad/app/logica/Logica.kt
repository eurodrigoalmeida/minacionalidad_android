package es.minacionalidad.app.logica

import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

// Regras do treino: as mesmas do site (web/src/logic.ts). Se mudar lá, mudar aqui.

enum class Lang(val codigo: String) {
    PT("pt"), EN("en"), ES("es");

    val locale: Locale get() = when (this) { PT -> Locale("pt", "BR"); EN -> Locale.ENGLISH; ES -> Locale("es", "ES") }

    companion object {
        fun de(codigo: String?): Lang = entries.firstOrNull { it.codigo == codigo } ?: ES
    }
}

/** Pergunta: id (1001 a 5999, o milhar é o assunto), enunciado, opções e índice da certa. */
data class Pergunta(val id: Int, val texto: String, val opcoes: List<String>, val certa: Int)

/** p = por que essa é a resposta, l = dica para lembrar. */
data class Explicacao(val p: String, val l: String)

data class Resposta(val id: Int, val ok: Boolean, val at: String? = null)
data class ProvaFeita(val s: Int, val at: String?)

enum class Modo(val banco: String) { TREINO("treino"), SIMULADO("simulado"), ERROS("erros"), DIA("dia"), ASSUNTO("assunto") }

data class Sessao(
    val modo: Modo,
    val ids: List<Int>,
    val n: Int? = null,
    val i: Int = 0,
    val ans: Map<Int, Int> = emptyMap(),
    val inicio: Long = System.currentTimeMillis(),
)

data class Errada(val id: Int, val q: String, val sua: String, val certa: String)
data class Resultado(val modo: Modo, val score: Int, val n: Int, val erradas: List<Errada>)

data class Assunto(val n: Int, val curto: Map<Lang, String>, val desc: Map<Lang, String>, val noExame: Int)

val ASSUNTOS = listOf(
    Assunto(1, mapOf(Lang.PT to "Governo e leis", Lang.EN to "Government and law", Lang.ES to "Gobierno y leyes"),
        mapOf(Lang.PT to "Rei, Constituição, Parlamento, eleições", Lang.EN to "King, Constitution, Parliament, elections", Lang.ES to "Rey, Constitución, Parlamento, elecciones"), 10),
    Assunto(2, mapOf(Lang.PT to "Direitos e deveres", Lang.EN to "Rights and duties", Lang.ES to "Derechos y deberes"),
        mapOf(Lang.PT to "Perguntas de verdadeiro ou falso", Lang.EN to "True or false questions", Lang.ES to "Preguntas de verdadero o falso"), 3),
    Assunto(3, mapOf(Lang.PT to "Mapa da Espanha", Lang.EN to "Map of Spain", Lang.ES to "Mapa de España"),
        mapOf(Lang.PT to "Comunidades, cidades, rios e montanhas", Lang.EN to "Regions, cities, rivers and mountains", Lang.ES to "Comunidades, ciudades, ríos y montañas"), 3),
    Assunto(4, mapOf(Lang.PT to "Cultura e história", Lang.EN to "Culture and history", Lang.ES to "Cultura e historia"),
        mapOf(Lang.PT to "Festas, artistas, livros e esporte", Lang.EN to "Festivals, artists, books and sport", Lang.ES to "Fiestas, artistas, libros y deporte"), 2),
    Assunto(5, mapOf(Lang.PT to "Vida na Espanha", Lang.EN to "Life in Spain", Lang.ES to "Vida en España"),
        mapOf(Lang.PT to "Documentos, saúde, escola, trabalho", Lang.EN to "Documents, health, school, work", Lang.ES to "Documentos, salud, escuela, trabajo"), 7),
)

val LETRAS = listOf("A", "B", "C")
const val SIM_SEGUNDOS = 45 * 60
const val NOTA_PASSA = 15
val MADRID: ZoneId = ZoneId.of("Europe/Madrid")

fun tOf(id: Int) = id / 1000
fun hojeMadrid(): LocalDate = LocalDate.now(MADRID)
fun diaDe(iso: String?): LocalDate? = try { iso?.let { Instant.parse(normIso(it)).atZone(MADRID).toLocalDate() } } catch (_: Exception) { null }
fun instanteDe(iso: String?): Long = try { iso?.let { Instant.parse(normIso(it)).toEpochMilli() } ?: 0L } catch (_: Exception) { 0L }

/** O Postgres devolve "2026-12-09T20:00:00.123456+00:00"; o Instant quer "Z" ou offset com segundos ok. */
fun normIso(s: String): String {
    var x = s.trim().replace(' ', 'T')
    if (x.endsWith("+00:00")) x = x.dropLast(6) + "Z"
    if (!x.endsWith("Z") && !Regex("[+-]\\d\\d:\\d\\d$").containsMatchIn(x)) x += "Z"
    return x
}

fun agoraIso(): String = Instant.now().toString()
fun diaMes(iso: String?): String = (diaDe(iso) ?: hojeMadrid()).format(DateTimeFormatter.ofPattern("dd/MM"))

/** Data do ano ligada a uma pergunta (assets/datas.json, cópia de web/src/data/datas.json). Chave "MM-dd". */
data class DataEspecial(val id: Int, val motivo: Map<Lang, String>)

class Banco(
    val perguntas: List<Pergunta>,
    val explicacoes: Map<Lang, Map<Int, Explicacao>>,
    val datas: Map<String, DataEspecial> = emptyMap(),
) {
    val porId: Map<Int, Pergunta> = perguntas.associateBy { it.id }
    val idsPorAssunto: Map<Int, List<Int>> = perguntas.groupBy { tOf(it.id) }.mapValues { e -> e.value.map { it.id } }
    val todosIds: List<Int> = perguntas.map { it.id }
}

data class Estat(var att: Int = 0, var ok: Int = 0, var last: Boolean = false)

fun stats(log: List<Resposta>): Map<Int, Estat> {
    val m = HashMap<Int, Estat>()
    for (e in log) { val s = m.getOrPut(e.id) { Estat() }; s.att++; if (e.ok) s.ok++; s.last = e.ok }
    return m
}

enum class Tag(val chave: String, val fundo: Long, val cor: Long) {
    NAO("tag_nao", 0xFFF0EFEF, 0xFF4A4344),
    BOM("tag_bom", 0xFFE3F3E9, 0xFF1F8A4C),
    MEDIO("tag_medio", 0xFFFFF4D2, 0xFF8A6400),
    PRECISA("tag_precisa", 0xFFFBE7E5, 0xFF961B29),
}

data class Tarefa(val assunto: Assunto, val ids: List<Int>, val total: Int, val seen: Int, val cov: Int, val acc: Double, val att: Int, val tag: Tag)

data class Calculo(
    val st: Map<Int, Estat>,
    val tarefas: List<Tarefa>,
    val readiness: Int,
    val nota: Int,
    val errIds: List<Int>,
    val weak: Tarefa?,
    val vistas: Int,
) { val temNota get() = vistas > 0 }

/**
 * Nota de hoje: quantas das 25 a pessoa acertaria se fizesse a prova agora.
 * Vale a última resposta de cada pergunta já vista; assunto não estudado conta como chute.
 */
fun calcular(banco: Banco, log: List<Resposta>): Calculo {
    val st = stats(log)
    var esperado = 0.0
    val tarefas = ASSUNTOS.map { t ->
        val ids = banco.idsPorAssunto[t.n].orEmpty()
        var seen = 0; var att = 0; var okLast = 0
        for (id in ids) { val s = st[id] ?: continue; seen++; att += s.att; if (s.last) okLast++ }
        val acc = if (seen > 0) okLast.toDouble() / seen else 0.0
        val cov = if (ids.isEmpty()) 0.0 else seen.toDouble() / ids.size
        val chute = if (ids.isEmpty()) 0.0 else ids.sumOf { 1.0 / banco.porId.getValue(it).opcoes.size } / ids.size
        esperado += t.noExame * (if (seen > 0) acc else chute)
        val tag = when {
            seen == 0 -> Tag.NAO
            acc >= 0.8 -> Tag.BOM
            acc >= 0.6 -> Tag.MEDIO
            else -> Tag.PRECISA
        }
        Tarefa(t, ids, ids.size, seen, (cov * 100).roundToInt(), acc, att, tag)
    }
    val nota = esperado.roundToInt().coerceIn(0, 25)
    val errIds = st.filter { !it.value.last }.keys.toList()
    val weak = tarefas.filter { it.seen > 0 && it.acc < 0.8 }.minByOrNull { it.acc }
    return Calculo(st, tarefas, ((nota / 25.0) * 100).roundToInt(), nota, errIds, weak, st.size)
}

/** Até 3 erros, depois as não vistas, depois as já acertadas. */
fun escolher(log: List<Resposta>, ids: List<Int>, n: Int, r: Random = Random.Default): List<Int> {
    val st = stats(log)
    val wrong = ids.filter { st[it]?.last == false }
    val unseen = ids.filter { st[it] == null }
    val rest = ids.filter { st[it]?.last == true }
    return (wrong.shuffled(r).take(3) + unseen.shuffled(r) + rest.shuffled(r)).take(n)
}

fun montarProva(banco: Banco, r: Random = Random.Default): Sessao {
    val ids = ASSUNTOS.flatMap { t -> banco.idsPorAssunto[t.n].orEmpty().shuffled(r).take(t.noExame) }
    return Sessao(Modo.SIMULADO, ids)
}

fun corrigir(banco: Banco, s: Sessao): Resultado {
    var score = 0
    val erradas = mutableListOf<Errada>()
    for (id in s.ids) {
        val q = banco.porId.getValue(id); val a = s.ans[id]
        if (a == q.certa) score++
        else erradas += Errada(id, q.texto, if (a == null) "" else "${LETRAS[a]}) ${q.opcoes[a]}", "${LETRAS[q.certa]}) ${q.opcoes[q.certa]}")
    }
    return Resultado(s.modo, score, s.ids.size, erradas)
}

private val MES_DIA = DateTimeFormatter.ofPattern("MM-dd")

private fun dataEspecial(banco: Banco, hoje: LocalDate): DataEspecial? =
    banco.datas[hoje.format(MES_DIA)]?.takeIf { banco.porId.containsKey(it.id) }

/** Em datas especiais (ex.: 30/01, aniversário do rei) a pergunta tem a ver com o dia; senão, rodízio. Igual ao site. */
fun perguntaDoDia(banco: Banco, hoje: LocalDate = hojeMadrid()): Pergunta {
    dataEspecial(banco, hoje)?.let { return banco.porId.getValue(it.id) }
    val dayN = hoje.toEpochDay()
    return banco.perguntas[(dayN % banco.perguntas.size).toInt()]
}

/** Por que a pergunta de hoje foi escolhida (só em data especial), no idioma da pessoa. */
fun motivoDoDia(banco: Banco, lang: Lang, hoje: LocalDate = hojeMadrid()): String? =
    dataEspecial(banco, hoje)?.motivo?.get(lang)

/** Nota da última prova de treino, e se vale refazer (3 dias ou 30 respostas depois). */
data class NotaProva(val nota: Int, val dias: Int, val depois: Int, val refazer: Boolean)

fun notaDaProva(log: List<Resposta>, history: List<ProvaFeita>): NotaProva? {
    val ult = history.maxByOrNull { instanteDe(it.at) } ?: return null
    val t = instanteDe(ult.at)
    val depois = if (t > 0) log.count { it.at != null && instanteDe(it.at) > t } else 0
    val dias = if (t > 0) (hojeMadrid().toEpochDay() - (diaDe(ult.at)?.toEpochDay() ?: hojeMadrid().toEpochDay())).toInt() else 0
    return NotaProva(ult.s, dias, depois, dias >= 3 || depois >= 30)
}

// Nome: maiúscula em cada palavra, partículas em minúscula.
private val PARTICULAS = setOf("da", "de", "do", "das", "dos", "e", "del", "la", "y")
fun capitalizar(v: String): String {
    val re = Regex("(^|[\\s-])(\\p{L}+)")
    return re.replace(v) { m ->
        val sep = m.groupValues[1]; val w = m.groupValues[2]
        sep + if (m.range.first > 0 && w.lowercase() in PARTICULAS) w.lowercase() else w.replaceFirstChar { it.uppercase() }
    }
}

fun semAcento(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

// Países e bandeiras (mesma ordem do sprite do site: 16 por linha)
val HISPANO = setOf("AR", "BO", "CL", "CO", "CR", "CU", "EC", "SV", "GT", "HN", "MX", "NI", "PA", "PY", "PE", "PR", "DO", "UY", "VE", "GQ")
val IBERO = setOf("BR", "PT", "AR", "BO", "CL", "CO", "CR", "CU", "EC", "SV", "GT", "HN", "MX", "NI", "PA", "PY", "PE", "PR", "DO", "UY", "VE", "AD")
val SPRITE = "BR,PT,AR,BO,CL,CO,CR,CU,EC,SV,GT,HN,MX,NI,PA,PY,PE,PR,DO,UY,VE,AD,AF,AL,DE,AO,AG,SA,DZ,AM,AU,AT,AZ,BS,BD,BB,BH,BE,BZ,BJ,BY,BA,BW,BN,BG,BF,BI,BT,CV,CM,KH,CA,QA,KZ,TD,CN,CY,SG,KM,CG,CD,KP,KR,CI,HR,DK,DJ,DM,EG,AE,ER,SK,SI,US,EE,SZ,ET,FJ,PH,FI,FR,GA,GM,GH,GE,GD,GR,GN,GQ,GW,GY,HT,NL,HU,YE,IN,ID,IR,IQ,IE,IS,IL,IT,JM,JP,JO,KI,KW,LA,LS,LV,LB,LR,LY,LI,LT,LU,MK,MG,MY,MW,MV,ML,MT,MA,MH,MU,MR,MM,FM,MZ,MD,MC,MN,ME,NA,NR,NP,NE,NG,NO,NZ,OM,PW,PK,PG,KE,KG,GB,CF,CZ,RO,RW,RU,WS,LC,KN,SM,ST,VC,SN,SL,RS,SC,SY,SO,LK,SD,SS,SE,CH,SR,TJ,TH,TW,TZ,TL,TG,TO,TT,TN,TM,TR,TV,UA,UG,UZ,VU,VA,VN,ZM,ZW,PS,XK".split(",")
val TOPO = listOf("BR", "MA", "CO", "RO", "VE", "GB", "IT", "CN", "PE", "UA", "HN", "AR", "DE", "FR", "EC", "PY", "BG", "CU", "BO", "PK", "PT", "DO")

fun eHispano(c: String) = c in HISPANO
fun eIbero(c: String) = c in IBERO

fun nomePais(code: String, lang: Lang): String {
    if (code == "XK") return when (lang) { Lang.PT -> "Kosovo"; Lang.EN -> "Kosovo"; Lang.ES -> "Kosovo" }
    val n = Locale("", code).getDisplayCountry(lang.locale)
    return if (n.isNullOrBlank()) code else n
}

data class Pais(val code: String, val nome: String)

fun listaPaises(lang: Lang, busca: String): List<Pais> {
    val q = semAcento(busca.trim())
    fun filtra(c: String) = q.isEmpty() || semAcento(nomePais(c, lang)).contains(q)
    val col = java.text.Collator.getInstance(lang.locale)
    val resto = SPRITE.filter { it !in TOPO && filtra(it) }.map { Pais(it, nomePais(it, lang)) }.sortedWith { a, b -> col.compare(a.nome, b.nome) }
    return TOPO.filter { filtra(it) }.map { Pais(it, nomePais(it, lang)) } + resto
}

// ---------- Meta do dia (Início 3e) ----------

/** Quantas respostas a pessoa deu hoje (dia de Madri). */
fun feitasHoje(log: List<Resposta>, hoje: java.time.LocalDate = hojeMadrid()): Int = log.count { diaDe(it.at) == hoje }

/** Dias seguidos com pelo menos uma resposta, contando até hoje (ou até ontem, se hoje ainda não estudou). */
fun diasSeguidos(log: List<Resposta>, hoje: java.time.LocalDate = hojeMadrid()): Int {
    val dias = log.mapNotNull { diaDe(it.at) }.toHashSet()
    var d = if (hoje in dias) hoje else hoje.minusDays(1)
    var n = 0
    while (d in dias) { n++; d = d.minusDays(1) }
    return n
}

// ---------- Senha (as mesmas regras do Supabase Auth e do site: Senha.tsx) ----------

/** Itens da lista "Sua senha precisa ter" (chave do texto, teste). Letras com acento não contam, como no Supabase. */
val REGRAS_SENHA: List<Pair<String, (String) -> Boolean>> = listOf(
    "req8" to { s -> s.length >= 8 },
    "reqMin" to { s -> s.any { it in 'a'..'z' } },
    "reqMai" to { s -> s.any { it in 'A'..'Z' } },
    "reqNum" to { s -> s.any { it in '0'..'9' } },
)

fun senhaForte(s: String): Boolean = s.length <= 72 && REGRAS_SENHA.all { it.second(s) }
