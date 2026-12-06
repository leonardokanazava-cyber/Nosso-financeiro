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
