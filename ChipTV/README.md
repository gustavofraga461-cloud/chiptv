# ChipTV 2.0 — reconstrução inicial

Projeto Android nativo Kotlin + Jetpack Compose, com cliente Xtream Codes, fallback entre os dois hosts configurados pelo proprietário, listagem de TV ao vivo/filmes/séries, consulta de episódios (`get_series_info`) e player ExoPlayer em orientação horizontal.

## Build
- JDK 17
- Android SDK 35
- Gradle 8.9
- GitHub Actions em `.github/workflows/android.yml`

## Login
A tela pede somente usuário e senha. O app tenta `http://imperio.cdn700.sbs:80` e, em caso de falha de autenticação/conexão, tenta `http://bombom.lat`.

## Segurança e limitações
Os dois hosts fornecidos usam HTTP. Portanto, usuário, senha e URLs de mídia não têm proteção TLS em trânsito. Esta configuração é apenas para teste com uma conta e conteúdo aos quais você tenha autorização. Não distribuir amplamente até obter HTTPS oficial do operador. O app não contém credenciais embutidas.

A compatibilidade depende da implementação Xtream Codes do servidor, dos formatos de mídia e das permissões da conta. O projeto ainda precisa ser compilado e testado em dispositivo real com uma conta autorizada. EPG, favoritos/histórico persistentes, download e controles parentais não estão incluídos nesta reconstrução.
