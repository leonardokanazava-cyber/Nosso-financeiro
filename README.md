# Nosso Financeiro

A versão oficial do aplicativo é mantida no **Floot**. O GitHub Pages funciona como endereço de acesso e redireciona para a aplicação oficial, evitando manter uma segunda interface web divergente.

- Aplicativo oficial: https://nossofinanceiro.floot.app
- GitHub Pages: https://leonardokanazava-cyber.github.io/Nosso-financeiro/

## Como funciona a publicação web

O workflow `.github/workflows/web-preview.yml` publica uma página de redirecionamento para o aplicativo do Floot. Assim, o acesso pelo GitHub Pages abre a mesma interface, autenticação, dados e funcionalidades da versão oficial do Floot.

As alterações da interface e das funcionalidades devem ser feitas no projeto Floot e publicadas por lá. O GitHub Pages não mantém uma cópia independente do frontend.

## Aplicativos nativos

O repositório ainda contém código Kotlin Multiplatform para Android/iOS. Esses projetos nativos são uma implementação separada e **não são sincronizados automaticamente** com a aplicação web do Floot. Não considerar os APKs ou builds nativos atuais como equivalentes à versão oficial do Floot.

## Segurança

Não adicionar senhas, tokens, chaves privadas, credenciais bancárias ou segredos ao repositório. A autenticação e os dados da versão web oficial são administrados pelo próprio aplicativo Floot.
