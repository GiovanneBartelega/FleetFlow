# FleetFlow integração de 25 de novembro

Esta é a integração do aplicativo FleetFlow até a entrega de 25/11. Ela reúne o app Android, a API Node.js, as migrations do MySQL, os indicadores de dashboard e os endpoints de relatórios.

## Integrantes

- Bruna Maria Marques
- Giovanne Maia Bartelega
- Gabriel Silva de Souza Claro
- Gabriel Assis Costa de Souza
- Douglas Henrique Alves
- Luis Felipe de Oliveira Brasil

## Tecnologias

- **Aplicativo:** Kotlin, Jetpack Compose e Android Studio.
- **Dados locais e sincronização:** Room/SQLite, DataStore e WorkManager.
- **Comunicação:** Retrofit e OkHttp; API REST em Node.js com Express e validação com Zod.
- **Banco de dados:** MySQL. A autenticação utiliza Google e tokens JWT.
- **Relatórios:** geração de PDF e CSV no Android, com compartilhamento.

## Funcionalidades incluídas

- Login, autenticação e perfis de acesso.
- Cadastros financeiros, veículos, ordens de serviço, rotas, viagens e abastecimentos.
- Viagens com checklist, validações de hodômetro, sincronização offline e resolução de conflitos.
- Alertas de manutenção e abastecimento.
- Detalhe financeiro da viagem, rentabilidade e custo por km.
- Home com seletor de período, gráfico de receitas e despesas, KPIs, despesas por categoria, ranking de veículos, previsão de caixa e alerta de saldo negativo.
- Relatórios financeiro, logístico e consolidado com dados tabulares para exportação em PDF e CSV.
- Tela de relatórios com filtros, geração de PDF e CSV e compartilhamento no Android.

## Requisitos

- Node.js 20 ou superior.
- MySQL 8.0.16 ou superior.
- Android Studio com **Gradle JDK 21** selecionado.
- Android SDK 35 para compilar; Android 7.0 (API 24) ou superior no aparelho.

## Baixar o projeto

No PowerShell ou no terminal do Android Studio, escolha a pasta onde deseja salvar o projeto e execute:

```powershell
git clone https://github.com/GiovanneBartelega/FleetFlow.git
cd FleetFlow
```

O projeto principal desta entrega está na branch `fleetflow-integrado-25-11`.

## Configurar o banco de dados

1. Crie ou selecione o schema `fleetflow` no MySQL Workbench.
   Em um banco já utilizado, faça backup e confira as migrations aplicadas antes de executar scripts novamente. Os scripts de dados de teste são destinados a desenvolvimento.
2. Execute os arquivos da pasta `database` nesta ordem:

   1. `001_schema.sql`
   2. `002_test_users.sql` (opcional)
   3. `003_demo_financeiro.sql` (opcional)
   4. `004_veiculos_21_10.sql`
   5. `005_rotas_viagens_checklist_28_10.sql`
   6. `006_abastecimentos_alertas_04_11.sql`
   7. `007_indices_relatorios_18_11.sql`
   8. `008_consultas_agregadas_18_11.sql`
   9. `009_massa_12_meses_18_11.sql` (somente para desenvolvimento e testes)

3. Para apagar somente os dados sintéticos criados pela migration 009, execute `database/rollback/009_remover_massa_12_meses.sql`.

## Executar a API

1. Na pasta do projeto, copie `.env.example` para `.env`:

   ```powershell
   Copy-Item .env.example .env
   ```

2. Edite `.env` com o endereço, usuário, senha e nome do banco MySQL (`DB_HOST`, `DB_PORT`, `DB_USER`, `DB_PASSWORD` e `DB_NAME`). Defina também um `JWT_SECRET` aleatório com pelo menos 32 caracteres. Não envie o `.env` nem suas credenciais para o GitHub.
   Para o login Google, configure `GOOGLE_CLIENT_IDS` com o ID de cliente Web usado pelo aplicativo e ajuste os clientes OAuth no Google Cloud. O app usa `default_web_client_id` em `app/src/main/res/values/strings.xml`; a configuração Android deve corresponder ao pacote `com.fleetflow.mobile` e ao SHA-1 do certificado com que o APK foi assinado. Usuários novos podem precisar de aprovação do administrador.
3. No terminal, na pasta do projeto, execute:

   ```powershell
   npm ci
   npm start
   ```

4. A API fica disponível em `http://localhost:3000`.
5. Para executar os testes automatizados:

   ```powershell
   npm test
   ```

O login de desenvolvimento (`DEV_LOGIN=true`) é apenas para testes locais. Não o habilite em produção.

## Endpoints de indicadores

- `GET /api/indicadores/kpis`
- `GET /api/indicadores/fluxo-caixa`
- `GET /api/indicadores/despesas-por-categoria`
- `GET /api/indicadores/rankings`
- `GET /api/indicadores/previsao-caixa`
- `GET /api/indicadores/alertas-saldo`

Os detalhes de parâmetros e permissões estão em `docs/backend-18-11.md`.

## Endpoints de relatórios

- `GET /api/relatorios/financeiro`
- `GET /api/relatorios/logistico`
- `GET /api/relatorios/consolidado`

Os detalhes dos filtros, totais e campos retornados estão em
`docs/CONTRATO-RELATORIOS-25-11.md`.

## Abrir o aplicativo Android

1. Abra esta pasta no Android Studio.
2. Em **File > Settings > Build Tools > Gradle**, selecione um **JDK 21** em Gradle JDK.
3. Aguarde a sincronização do Gradle.
4. Execute **Build > Clean and Assemble Project with Tests** ou rode o app no emulador.
5. O emulador usa `http://10.0.2.2:3000/` para acessar a API que está rodando no computador.

## Gerar e instalar o APK em um celular Android

As instruções abaixo geram um **APK debug para testes** em uma rede local. Ele contém o aplicativo, mas não inclui a API nem o banco de dados: a API e o MySQL devem estar configurados e em execução no computador.

1. Conecte o celular e o computador à mesma rede Wi-Fi. No computador, abra o PowerShell e execute `ipconfig`. Anote o **Endereço IPv4** da conexão Wi-Fi, por exemplo `192.168.1.100`.
2. Inicie o MySQL e, na pasta do projeto, execute `npm ci` e `npm start`, após configurar o `.env` conforme a seção anterior. Mantenha esse terminal aberto.
3. Em outro terminal, também na pasta do projeto, gere o APK com o IPv4 do computador. Substitua `192.168.1.100` pelo endereço encontrado e mantenha a barra `/` no final:

   ```powershell
   .\gradlew.bat :app:assembleDebug "-PFLEETFLOW_API_URL=http://192.168.1.100:3000/"
   ```

4. Aguarde `BUILD SUCCESSFUL`. O APK ficará em `app\build\outputs\apk\debug\app-debug.apk`.
5. Transfira o arquivo para o celular, por cabo USB ou por um meio confiável. Abra o APK no aparelho e, se o Android solicitar, permita a instalação para o aplicativo usado para abrir o arquivo. Conclua a instalação; depois você pode desativar essa permissão novamente.
6. Abra o FleetFlow no celular e faça login com uma conta autorizada. Para o login Google funcionar, confira a configuração OAuth e a assinatura do APK descritas na seção **Executar a API**.

Se o app não conectar, confirme o IPv4, a porta, a rede, se a API está ligada e se o firewall permite conexões locais na porta da API. Se o IP mudar, gere e instale o APK novamente com o novo endereço. `10.0.2.2` é exclusivo do emulador e não aponta para o computador a partir de um celular físico.

**Segurança:** HTTP e acesso pela rede local são apenas para testes em ambiente confiável. Para disponibilizar o sistema publicamente, configure uma API acessível por HTTPS e trate adequadamente autenticação, segredos e infraestrutura. Para publicar na Play Store, gere um pacote assinado usando **Build > Generate Signed App Bundle or APK** e mantenha a chave de assinatura protegida.

## Testes de conferência do banco

Depois de executar a massa de dados, rode:

- `database/conferencia/04_views_agregadas_vs_tabelas.sql`
- `database/conferencia/05_integridade_massa_12_meses.sql`

Os arquivos verificam as views agregadas, viagens, hodômetros, abastecimentos e integridade da massa de testes.
