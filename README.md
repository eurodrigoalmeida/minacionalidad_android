# Mi Nacionalidad para Android

App nativo (Kotlin + Jetpack Compose) do Mi Nacionalidad. Usa o **mesmo Supabase do site**
(projeto `qfnmjoxzxuojgqgqslxo`), as mesmas tabelas e as mesmas 300 perguntas com explicações em PT, ES e EN.

- Android 6.0 ou mais novo (minSdk 23), pensado para celular antigo: sem bibliotecas pesadas.
- Visual da V7 do protótipo (celular alinhado com a web v3). Login Android: Google + e-mail (sem Apple).
- Cadastro obrigatório. Saudação sempre "¡Hola, Nome!". DELE A2 escondido para nacionalidades hispanofalantes.
- Respeita as chaves do painel admin (`feature_flags`): estudar, prova, assuntos, erros, evolucao, ajuda, assinatura, login_google, ouvir.
- Botão "Excluir minha conta" (chama a função `excluir_minha_conta` do banco).

## Abrir e rodar no Android Studio

1. Android Studio > **File > Open** > escolha a pasta `minacionalidad_android` > **Open**.
2. Espere o Gradle terminar de sincronizar (barra embaixo). Se ele pedir para instalar o SDK 35, aceite.
3. No topo, escolha o emulador (ex.: Pixel 4a, Android 10) e clique no triângulo verde **Run 'app'**.

O login com Google só funciona depois do passo do SHA-1 abaixo. O login com e-mail funciona direto.

## Login com Google (uma vez só, no Google Cloud)

O app usa o mesmo cliente "Web" do site como `serverClientId`. O Google só aceita o app se existir
também um cliente **Android** com o nome do pacote e a impressão digital (SHA-1) da chave que assinou o app.

1. Descobrir o SHA-1: no Android Studio, aba **Gradle** (lateral direita) > `MiNacionalidad > app > Tasks > android > signingReport`
   (ou no Terminal do Android Studio: `./gradlew signingReport`). Copie a linha `SHA1` da variante `debug`.
2. https://console.cloud.google.com > projeto `mi-nacionalidad` > **APIs e serviços > Credenciais** >
   **Criar credenciais > ID do cliente OAuth** > Tipo **Android**.
3. Nome: `Android Mi Nacionalidad (debug)`. Nome do pacote: `es.minacionalidad.app`. SHA-1: cole o valor. **Criar**.
4. Não precisa copiar nada de volta para o app.

Na publicação na Play Store, repetir o passo 2 e 3 com o SHA-1 da "chave de assinatura do app" que aparece no Play Console.

## Configuração

Os valores públicos (URL do Supabase, chave publicável, ID do cliente Web do Google) estão em `app/build.gradle.kts`.
Para trocar sem mexer no código, coloque no `local.properties`: `supabase.url=`, `supabase.key=`, `google.webClientId=`.
Nenhum segredo vai para o app.

## Atualizar perguntas e textos

Os arquivos em `app/src/main/assets` vêm do site (`minacionalidad/web/src/data` e `web/src/i18n.ts` + `textos.ts`).
Textos que só existem no app ficam em `app/src/main/java/es/minacionalidad/app/data/TextosApp.kt`.
O teste `LogicaTest` confere que as 300 perguntas têm explicação nos 3 idiomas e que PT, ES e EN têm as mesmas chaves.

## Publicar na Play Store

- Alvo: API 36 (a Play exige para apps novos desde 31/08/2026). AGP 8.10.1, Gradle 8.11.1, JDK 21.
- Chave de upload: fica só no Mac, fora do git. `keystore.properties` na raiz do projeto com
  `storeFile=` (caminho do .jks), `storePassword=`, `keyAlias=upload`, `keyPassword=`. Sem esse arquivo o release sai sem assinatura.
- Gerar o pacote: `./gradlew bundleRelease` > `app/build/outputs/bundle/release/app-release.aab`.
- A Play guarda a chave de assinatura do app (Play App Signing). Depois do primeiro envio, criar no Google Cloud
  um cliente OAuth Android com o SHA-1 da "chave de assinatura do app" (Play Console > Testar e lançar > Configuração > Integridade do app).
- Cada envio novo precisa de `versionCode` maior.
