# FleetFlow integração de 25 de novembro

Este pacote parte da integração completa de 18/11 e acrescenta a entrega de back-end prevista para 25/11.

## Incluído nesta integração

- Aplicativo Android, API Node.js e banco de dados da integração de 18/11.
- `GET /api/relatorios/financeiro` para movimentações, totais e resumo por categoria.
- `GET /api/relatorios/logistico` com uma linha por viagem encerrada.
- `GET /api/relatorios/consolidado`, que reúne os blocos financeiro e logístico em uma resposta.
- Testes automatizados da API, incluindo o contrato dos relatórios.
- Tela de relatórios do ZIP de Douglas e Gabriel, com exportação PDF, CSV e compartilhamento.
- Relatórios por transação, por viagem e agrupados por veículo, rota ou motorista.
- Permissão financeira restrita aos perfis Administrador e Financeiro; Gestor de Frota pode consultar os relatórios de frota.

## Banco de dados

Não há migration nova para a entrega de 25/11. Os relatórios consultam as tabelas já existentes de movimentações, viagens, abastecimentos, veículos, rotas e usuários.

O contrato completo para gerar PDF e CSV está em `docs/CONTRATO-RELATORIOS-25-11.md`.

O cronograma também atribui à equipe de dados a conferência dos relatórios e a rotina de backup e teste de restauração. Não foram entregues novos arquivos dessa equipe neste pacote; essas tarefas precisam ser confirmadas com o grupo.

O PDF e o CSV são gerados no Android com APIs Kotlin/Android. O cronograma menciona bibliotecas .NET, que não se aplicam ao aplicativo Kotlin.
