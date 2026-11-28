import test from 'node:test';
import assert from 'node:assert/strict';
import { makeFakePool, makeUser, startServer, tokenFor } from './helpers.js';

test('relatórios validam período e respeitam as permissões', async () => {
  const admin = makeUser({ id: '11111111-1111-4111-8111-111111111111', perfil: 'Administrador' });
  const motorista = makeUser({ id: '22222222-2222-4222-8222-222222222222', perfil: 'OperadorMotorista' });
  const app = await startServer({ pool: makeFakePool({ users: [admin, motorista] }) });
  try {
    const ok = await app.request('GET', '/api/relatorios/custo-km?inicio=2026-11-01&fim=2026-11-11', { token: tokenFor(admin.Id) });
    assert.equal(ok.status, 200);
    assert.deepEqual(ok.body.grupos, []);
    assert.equal(ok.body.totais.custoPorKm, null);

    const invalido = await app.request('GET', '/api/relatorios/rentabilidade?inicio=2026-11-12&fim=2026-11-11', { token: tokenFor(admin.Id) });
    assert.equal(invalido.status, 400);

    const proibido = await app.request('GET', '/api/relatorios/custo-km?inicio=2026-11-01&fim=2026-11-11', { token: tokenFor(motorista.Id) });
    assert.equal(proibido.status, 403);
  } finally { await app.close(); }
});

test('relatórios financeiro e logístico expõem contratos tabulares para PDF e CSV', async () => {
  const admin = makeUser({ id: '33333333-3333-4333-8333-333333333333', perfil: 'Administrador' });
  const app = await startServer({ pool: makeFakePool({ users: [admin] }) });
  try {
    const financeiro = await app.request(
      'GET',
      '/api/relatorios/financeiro?inicio=2026-11-01&fim=2026-11-30',
      { token: tokenFor(admin.Id) },
    );
    assert.equal(financeiro.status, 200);
    assert.deepEqual(financeiro.body.totais, { transacoes: 0, receitas: 0, despesas: 0, resultado: 0 });
    assert.deepEqual(financeiro.body.transacoes, []);
    assert.deepEqual(financeiro.body.resumoPorCategoria, []);

    const consolidado = await app.request(
      'GET',
      '/api/relatorios/consolidado?inicio=2026-11-01&fim=2026-11-30',
      { token: tokenFor(admin.Id) },
    );
    assert.equal(consolidado.status, 200);
    assert.deepEqual(consolidado.body.financeiro, {
      totais: { transacoes: 0, receitas: 0, despesas: 0, resultado: 0 },
      transacoes: [], resumoPorCategoria: [],
    });
    assert.deepEqual(consolidado.body.logistico.linhas, []);

    const logistico = await app.request(
      'GET',
      '/api/relatorios/logistico?inicio=2026-11-01&fim=2026-11-30',
      { token: tokenFor(admin.Id) },
    );
    assert.equal(logistico.status, 200);
    assert.deepEqual(logistico.body.linhas, []);
    assert.equal(logistico.body.totais.viagens, 0);
    assert.equal(logistico.body.totais.custoPorKm, null);
    assert.equal(logistico.body.totais.consumoMedio, null);
  } finally { await app.close(); }
});

test('perfis financeiros acessam dados financeiros e gestor acessa apenas relatórios de frota', async () => {
  const users = ['Administrador', 'Financeiro', 'GestorFrota', 'OperadorMotorista'].map((perfil, i) =>
    makeUser({ id: `${i + 1}0000000-0000-4000-8000-000000000000`, perfil }));
  const app = await startServer({ pool: makeFakePool({ users }) });
  try {
    for (const user of users) {
      for (const endpoint of ['financeiro', 'consolidado', 'logistico']) {
        const result = await app.request('GET', `/api/relatorios/${endpoint}?inicio=2026-11-01&fim=2026-11-30`, { token: tokenFor(user.Id) });
        const permitidos = endpoint === 'logistico' ? ['Administrador', 'Financeiro', 'GestorFrota'] : ['Administrador', 'Financeiro'];
        assert.equal(result.status, permitidos.includes(user.PerfilNome) ? 200 : 403, `${user.PerfilNome} ${endpoint}`);
      }
    }
  } finally { await app.close(); }
});

test('relatório logístico devolve a data UTC padronizada e calcula indicadores por viagem', async () => {
  const admin = makeUser({ id: '55555555-5555-4555-8555-555555555555', perfil: 'Administrador' });
  const pool = makeFakePool({ users: [admin], handlers: [(sql) => sql.startsWith('WITH financeiro AS') ? [[{
    Id: 'viagem', DataFechamento: '2026-11-09 23:56:00.000', Rota: 'Rota', Veiculo: 'ABC1D23', Motorista: 'Ana', KmRodados: 200, Receitas: 900, Despesas: 300, Litros: 40,
  }]] : undefined] });
  const app = await startServer({ pool });
  try {
    const result = await app.request('GET', '/api/relatorios/logistico?inicio=2026-11-01&fim=2026-11-30', { token: tokenFor(admin.Id) });
    assert.equal(result.status, 200);
    assert.equal(result.body.linhas[0].data, '2026-11-09T23:56:00.000Z');
    assert.equal(result.body.linhas[0].resultado, 600);
    assert.equal(result.body.linhas[0].custoPorKm, 1.5);
    assert.equal(result.body.linhas[0].consumoMedio, 5);
  } finally { await app.close(); }
});
