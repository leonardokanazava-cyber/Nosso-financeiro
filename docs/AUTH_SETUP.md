# Configuração de autenticação

## Métodos previstos

1. Continuar com Google.
2. Entrar com e-mail e senha.
3. Criar conta com e-mail e senha.
4. Recuperar senha por e-mail.

A autenticação Google serve somente para identificar e autenticar a conta no Nosso Financeiro. Não será solicitado acesso à caixa de entrada do Gmail.

## Supabase

Projeto: `hqnhtoonoyuvrdkxjrlo`

URL: `https://hqnhtoonoyuvrdkxjrlo.supabase.co`

O app deve receber a URL e a chave publishable por configuração de build. Não incluir service_role nem qualquer chave secreta no cliente.

O banco já possui as tabelas de perfis, workspaces e membros, além das tabelas financeiras. O trigger de criação de usuário cria o perfil e o workspace pessoal no cadastro.

## Google OAuth — pendências externas

Para habilitar o botão Google em produção:

1. Configurar o projeto no Google Cloud.
2. Configurar a tela de consentimento e os escopos básicos `openid`, e-mail e perfil.
3. Criar credenciais OAuth adequadas para Android e iOS, incluindo os identificadores de aplicativo e a impressão SHA-1 de assinatura Android.
4. Registrar os Client IDs no provedor Google do Supabase.
5. Configurar os redirect/deep links do app no Supabase e nas plataformas.

A configuração dos Client IDs precisa ser fornecida pelo proprietário do projeto Google Cloud.

## Critérios de aceite

- Cadastro por e-mail cria usuário, perfil e workspace pessoal.
- Login por e-mail inicia uma sessão válida.
- Recuperação envia o fluxo de redefinição ao endereço cadastrado.
- Login Google autentica no Supabase sem pedir permissão de leitura do Gmail.
- Logout encerra a sessão local.
- Nenhuma credencial privilegiada é distribuída no app.


## Configuração local do aplicativo

### Android

Crie um arquivo `local.properties` na raiz do repositório (ele já está no .gitignore) com:

```properties
SUPABASE_URL=https://hqnhtoonoyuvrdkxjrlo.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_COLE_A_CHAVE_PUBLICAVEL_AQUI
```

A chave publishable é própria para cliente. Nunca use `sb_secret` nem `service_role`.

### iOS

No `iosApp/Info.plist`, substitua `CONFIGURE_WITH_SUPABASE_PUBLISHABLE_KEY` pela chave publishable do projeto. A URL já está preenchida.

### Redirect de autenticação

Adicione `nossofinanceiro://login-callback` à lista de Redirect URLs em Supabase > Authentication > URL Configuration.

O esquema de deep link já está declarado no manifesto Android e no Info.plist iOS. O login Google também depende de habilitar Google em Authentication > Providers e registrar as credenciais OAuth Web/Android/iOS no Google Cloud. O app não pede acesso à caixa de entrada do Gmail.

### Observação sobre a compilação iOS

O repositório contém o host SwiftUI e o framework compartilhado Kotlin, mas ainda é necessário gerar/configurar o projeto Xcode `iosApp.xcodeproj` com o target iOS e a fase de build Gradle do framework antes de arquivar/assinar o app.
