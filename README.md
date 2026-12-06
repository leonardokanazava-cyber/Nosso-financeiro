# Nosso Financeiro

Aplicativo **web responsivo**, em português brasileiro, preparado para celular e computador. A versão publicada é web/PWA; não há requisito de aplicativo Android ou iOS nativo.

## Cadastro independente por pessoa
- Qualquer pessoa pode criar sua própria conta com nome, e-mail e senha.
- O Supabase cria automaticamente um perfil, um espaço financeiro individual e a associação de proprietário por meio do gatilho `on_auth_user_created_finance`.
- Cada pessoa acessa somente os espaços aos quais pertence, conforme as políticas RLS do banco.
- O cadastro não importa nem compartilha automaticamente dados de outras pessoas.
- Se a confirmação de e-mail estiver desativada, a sessão criada no cadastro é aproveitada para entrar imediatamente. Se estiver ativada, a pessoa confirma o endereço e depois faz login.

## Funcionalidades em evolução
Painel financeiro, lançamentos, contas, cartões, despesas recorrentes, dívidas, histórico e assistente financeiro.

## Backend Supabase
Projeto: `hqnhtoonoyuvrdkxjrlo`
URL: `https://hqnhtoonoyuvrdkxjrlo.supabase.co`

O cliente web deve usar somente a chave publishable/anon. Nunca incluir `service_role` ou chaves secretas no aplicativo.
