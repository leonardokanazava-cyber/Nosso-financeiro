# Nosso Financeiro

Aplicativo financeiro multiplataforma para Android e iOS, planejado com Kotlin Multiplatform e Supabase.

## Autenticação
- Login com Google.
- Login e cadastro com e-mail e senha.
- Recuperação de senha.

O login Google autentica a conta no Nosso Financeiro e não solicita acesso à caixa de entrada do Gmail.

## Backend Supabase
Projeto: `hqnhtoonoyuvrdkxjrlo`
URL: `https://hqnhtoonoyuvrdkxjrlo.supabase.co`

O cliente mobile deve usar apenas a chave publishable/anon. Nunca incluir `service_role` ou chaves secretas no aplicativo.

## Próximas etapas
- Criar estrutura Kotlin Multiplatform compilável.
- Implementar telas e fluxos de autenticação.
- Configurar OAuth Google no Supabase e nas plataformas Android/iOS.
- Testar os fluxos em Android e iOS.
