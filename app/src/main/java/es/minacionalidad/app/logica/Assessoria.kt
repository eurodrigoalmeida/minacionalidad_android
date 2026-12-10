package es.minacionalidad.app.logica

/**
 * Teste A/B da página de assessoria (igual ao site, web/src/telas.tsx).
 * A: a pessoa deixa só o WhatsApp e a assessoria chama.
 * B: botão verde abre o WhatsApp da assessoria com mensagem pronta.
 * O sorteio vem do id da conta, com a mesma conta do site, então a pessoa vê a mesma versão no site e no app.
 */
fun varianteDoId(id: String): String {
    var h = 0L
    for (ch in id) h = (h * 31 + ch.code) and 0xFFFFFFFFL
    return if (h % 2 == 0L) "a" else "b"
}

/** Sem número da assessoria configurado no painel, todo mundo vê a A. */
fun escolherVariante(versao: String, numero: String, id: String): String {
    if (numero.none { it.isDigit() }) return "a"
    if (versao == "a" || versao == "b") return versao
    return varianteDoId(id.ifEmpty { "anonimo" })
}

/**
 * Teste A/B da tela que pede para ativar as notificações (depois de completar o perfil).
 * A: notificação de exemplo + pergunta do dia. B: novidades da nacionalidade em destaque.
 * Sorteio separado do da assessoria (o id ganha o sufixo ":notif"), para os dois testes não andarem juntos.
 */
fun escolherVarianteNotif(versao: String, id: String): String {
    if (versao == "a" || versao == "b") return versao
    return varianteDoId(id.ifEmpty { "anonimo" } + ":notif")
}
