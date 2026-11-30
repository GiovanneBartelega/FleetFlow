import test from 'node:test';
import assert from 'node:assert/strict';
import { makeFakePool, makeUser, startServer, tokenFor } from './helpers.js';

const tripId = '11111111-1111-4111-8111-111111111111';
const people = ['Administrador', 'GestorFrota', 'Financeiro', 'OperadorMotorista'].map((perfil, i) =>
  makeUser({ id: `${i + 2}0000000-0000-4000-8000-000000000000`, perfil }));

async function fixture({ status = 'Encerrada', movements = 0, fuels = 0, exists = true } = {}) {
  const pool = makeFakePool({ users: people, handlers: [(sql) => {
    if (sql.startsWith('SELECT * FROM viagens WHERE Id = ?')) return [exists ? [{ Id: tripId, Status: status }] : []];
    if (sql.startsWith('SELECT COUNT(*) AS total FROM movimentacoes WHERE ViagemId')) return [[{ total: movements }]];
    if (sql.startsWith('SELECT COUNT(*) AS total FROM abastecimentos WHERE ViagemId')) return [[{ total: fuels }]];
    return undefined;
  }] });
  const state = { commits: 0, rollbacks: 0 };
  pool.getConnection = async () => ({
    query: pool.query.bind(pool),
    beginTransaction: async () => {},
    commit: async () => { state.commits++; },
    rollback: async () => { state.rollbacks++; },
    release: () => {},
  });
  const api = await startServer({ pool });
  return { api, pool, state, request: (perfil, id = tripId) => api.request('DELETE', `/api/viagens/${id}`, { token: tokenFor(people.find((p) => p.PerfilNome === perfil).Id) }) };
}

test('exclusão lógica de viagem encerrada não altera hodômetro nem deleta registros relacionados', async () => {
  for (const perfil of ['Administrador', 'GestorFrota']) {
    const f = await fixture();
    try {
      const result = await f.request(perfil);
      assert.equal(result.status, 204);
      assert.equal(f.state.commits, 1);
      assert.ok(f.pool.calls.some((c) => c.sql === 'UPDATE viagens SET Ativo = 0 WHERE Id = ? AND Ativo = 1' && c.params[0] === tripId));
      assert.ok(!f.pool.calls.some((c) => /^(UPDATE veiculos|DELETE )/.test(c.sql)));
    } finally { await f.api.close(); }
  }
});

test('exclusão bloqueia perfil não autorizado, viagens abertas e registros vinculados', async () => {
  for (const perfil of ['Financeiro', 'OperadorMotorista']) {
    const f = await fixture();
    try { assert.equal((await f.request(perfil)).status, 403); } finally { await f.api.close(); }
  }
  for (const [options, code] of [
    [{ status: 'Aberta' }, 'TRIP_OPEN'],
    [{ movements: 1 }, 'TRIP_HAS_LINKED_RECORDS'],
    [{ fuels: 1 }, 'TRIP_HAS_LINKED_RECORDS'],
  ]) {
    const f = await fixture(options);
    try {
      const result = await f.request('Administrador');
      assert.equal(result.status, 409);
      assert.equal(result.body.error.code, code);
      assert.equal(f.state.rollbacks, 1);
      assert.ok(!f.pool.calls.some((c) => c.sql.startsWith('UPDATE viagens SET Ativo = 0')));
    } finally { await f.api.close(); }
  }
});

test('exclusão de viagem inexistente ou id inválido não altera registros', async () => {
  const f = await fixture({ exists: false });
  try {
    assert.equal((await f.request('Administrador')).status, 404);
    assert.equal((await f.request('Administrador', 'invalido')).status, 400);
    assert.ok(!f.pool.calls.some((c) => c.sql.startsWith('UPDATE viagens SET Ativo = 0')));
  } finally { await f.api.close(); }
});

