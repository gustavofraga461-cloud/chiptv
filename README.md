# ChipTV — projeto Android inicial

Aplicativo Android nativo em Kotlin/Jetpack Compose com integração Xtream Codes API e reprodução via ExoPlayer.

## Requisitos
- Android Studio recente
- JDK 17
- Android SDK 35
- Acesso autorizado a um servidor Xtream Codes compatível

## Como abrir
1. Extraia o ZIP.
2. Abra a pasta `ChipTV` no Android Studio.
3. Aguarde a sincronização do Gradle.
4. Execute em um dispositivo Android ou emulador.

## Login
Informe a URL base do servidor (sem `player_api.php`), usuário e senha fornecidos pelo seu provedor. Por segurança, o app exige HTTPS.

## Escopo incluído
- Autenticação pelo endpoint `player_api.php`.
- Listagem de canais ao vivo, filmes e séries.
- Reprodução usando ExoPlayer.
- Interface escura com identidade ChipTV.

## Importante antes de produção
Este é um ponto de partida funcional de integração, não uma versão certificada/publicável. A compatibilidade varia conforme o painel e os formatos liberados pelo fornecedor. A API Xtream Codes não é um padrão público único: valide os endpoints e formatos com o provedor. Não inclui EPG, categorias/filtros avançados, persistência segura de credenciais, favoritos/histórico persistentes, controle parental ou testes em dispositivos reais. Não distribua conteúdo sem autorização dos respectivos titulares.
