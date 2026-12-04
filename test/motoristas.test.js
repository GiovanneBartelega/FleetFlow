import test from 'node:test';
import assert from 'node:assert/strict';
import { makeFakePool, makeUser, startServer, tokenFor } from './helpers.js';

const user = (perfil, digit) => makeUser({ perfil, id: `${digit.repeat(8)}-${digit.repeat(4)}-4${digit.repeat(3)}-8${digit.repeat(3)}-${digit.repeat(12)}` });
const manager = user('GestorFrota', '1');
const admin = user('Administrador', '2');
const driver = user('OperadorMotorista', '3');
const financial = user('Financeiro', '4');
const perfilId = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa';

test('motorista pré-cadastrado vincula ao Google apenas com e-mail verificado', async () => {
  const user = makeUser({ id: driver.Id, perfil: 'OperadorMotorista', subject: 'pre-123', email: 'ana@exemplo.com' });
  for (const verified of [true, false]) {
    const pool = makeFakePool({ users: [user] });
    const app = await startServer({ pool, verifyGoogleToken: async () => ({
      sub: 'google-motorista', email: 'ANA@EXEMPLO.COM', emailVerified: verified, nome: 'Ana', foto: null,
    }) });
    try {
      const response = await app.request('POST', '/api/auth/google', { body: { idToken: 'x'.repeat(30) } });
      assert.equal(response.status, verified ? 200 : 403);
      const update = pool.calls.find((call) => call.sql.startsWith('UPDATE usuarios SET GoogleSubjectId'));
      if (verified) {
        assert.deepEqual(update.params, ['google-motorista', driver.Id]);
        assert.equal(response.body.usuario.perfil.nome, 'OperadorMotorista');
      } else {
        assert.equal(update, undefined);
        assert.equal(response.body.error.code, 'EMAIL_NOT_VERIFIED');
      }
    } finally { await app.close(); }
  }
});

test('gestor e administrador cadastram motorista associado ao perfil e ao login Google', async () => {
  const pool = makeFakePool({ users: [manager, admin], handlers: [
    (sql) => sql.startsWith('SELECT Id FROM perfis WHERE Nome = ?') ? [[{ Id: perfilId }]] : undefined,
  ] });
  const app = await startServer({ pool });
  try {
    for (const person of [manager, admin]) {
      const response = await app.request('POST', '/api/motoristas', {
        token: tokenFor(person.Id), body: { nome: ' Ana Souza ', email: ' ANA@EXEMPLO.COM ', categoriaCnh: 'D', validadeCnh: '2028-05-01' },
      });
      assert.equal(response.status, 201);
      assert.match(response.body.id, /^[0-9a-f-]{36}$/);
      assert.equal(response.body.nome, 'Ana Souza');
      assert.equal(response.body.email, 'ana@exemplo.com');
      assert.equal(response.body.categoriaCnh, 'D');
      assert.equal(response.body.validadeCnh, '2028-05-01');
      const insert = pool.calls.filter((call) => call.sql.startsWith('INSERT INTO usuarios')).at(-1);
      assert.equal(insert.params[4], perfilId);
      assert.match(insert.params[3], /^pre-/);
      assert.match(insert.sql, /'Ativo'/);
    }
  } finally { await app.close(); }
});

test('cadastro não aceita dados inválidos, e-mail duplicado ou usuários sem permissão', async () => {
  const pool = makeFakePool({ users: [manager, financial, driver], handlers: [
    (sql) => sql.startsWith('SELECT Id FROM perfis WHERE Nome = ?') ? [[{ Id: perfilId }]] : undefined,
    (sql) => { if (sql.startsWith('INSERT INTO usuarios')) { const err = new Error('uq_usuarios_email'); err.code = 'ER_DUP_ENTRY'; throw err; } return undefined; },
  ] });
  const app = await startServer({ pool });
  try {
    for (const person of [driver, financial]) {
      for (const method of ['GET', 'POST']) {
        const response = await app.request(method, '/api/motoristas', { token: tokenFor(person.Id), ...(method === 'POST' ? { body: { nome: 'Ana', email: 'ana@exemplo.com' } } : {}) });
        assert.equal(response.status, 403);
      }
    }
    for (const body of [{ nome: '', email: 'a@b.com' }, { nome: 'Ana', email: 'errado' }, { nome: 'Ana', email: 'a@b.com', categoriaCnh: 'Z' }, { nome: 'Ana', email: 'a@b.com', validadeCnh: '2028-02-30' }]) {
      const response = await app.request('POST', '/api/motoristas', { token: tokenFor(manager.Id), body });
      assert.equal(response.status, 400);
    }
    const duplicate = await app.request('POST', '/api/motoristas', { token: tokenFor(manager.Id), body: { nome: 'Ana', email: 'ana@exemplo.com' } });
    assert.equal(duplicate.status, 409);
    assert.match(duplicate.body.error.message, /e-mail/);
  } finally { await app.close(); }
});

test('lista mostra apenas o contrato mínimo e usa busca parametrizada', async () => {
  const pool = makeFakePool({ users: [manager], handlers: [
    (sql) => sql.startsWith('SELECT u.Id, u.Nome, u.Email, u.CategoriaCnh') ? [[{ Id: driver.Id, Nome: 'Ana', Email: 'ana@exemplo.com', CategoriaCnh: 'D', ValidadeCnh: '2028-05-01', GoogleSubjectId: 'não-expor' }]] : undefined,
  ] });
  const app = await startServer({ pool });
  try {
    const response = await app.request('GET', '/api/motoristas?busca=Ana', { token: tokenFor(manager.Id) });
    assert.equal(response.status, 200);
    assert.deepEqual(response.body.data, [{ id: driver.Id, nome: 'Ana', email: 'ana@exemplo.com', categoriaCnh: 'D', validadeCnh: '2028-05-01' }]);
    const call = pool.calls.find((entry) => entry.sql.startsWith('SELECT u.Id, u.Nome, u.Email, u.CategoriaCnh'));
    assert.match(call.sql, /p.Nome = 'OperadorMotorista'/);
    assert.match(call.sql, /u.Status = 'Ativo'/);
    assert.deepEqual(call.params, ['%Ana%', '%Ana%']);
  } finally { await app.close(); }
});

test('ao abrir viagem, gestor não pode atribuir outro usuário que não seja motorista ativo', async () => {
  const pool = makeFakePool({ users: [manager], handlers: [
    (sql) => sql.startsWith('SELECT Id FROM rotas WHERE') ? [[{ Id: perfilId }]] : undefined,
    (sql) => sql.startsWith('SELECT u.Id FROM usuarios u JOIN perfis p') ? [[]] : undefined,
  ] });
  const app = await startServer({ pool });
  try {
    const response = await app.request('POST', '/api/viagens/abrir', { token: tokenFor(manager.Id), body: {
      rotaId: perfilId, veiculoId: perfilId, motoristaId: driver.Id, hodometroInicial: 100,
    } });
    assert.equal(response.status, 400);
    assert.match(response.body.error.message, /Motorista não encontrado ou inativo/);
    assert.equal(pool.calls.some((entry) => entry.sql.startsWith('INSERT INTO viagens')), false);
  } finally { await app.close(); }
});

test('gestor vincula motorista ativo à viagem e motorista continua podendo abrir a própria viagem', async () => {
  let motoristaSalvo;
  const pool = makeFakePool({ users: [manager, driver], handlers: [
    (sql) => sql.startsWith('SELECT Id FROM rotas WHERE') ? [[{ Id: perfilId }]] : undefined,
    (sql) => sql.startsWith('SELECT Id FROM usuarios WHERE') ? [[{ Id: driver.Id }]] : undefined,
    (sql, params) => sql.startsWith('SELECT u.Id FROM usuarios u JOIN perfis p') ? [[{ Id: params[0] }]] : undefined,
    (sql) => sql.startsWith('SELECT * FROM veiculos WHERE') ? [[{ Id: perfilId, Status: 'Disponivel', HodometroAtual: 90 }]] : undefined,
    (sql) => sql.startsWith('SELECT COUNT(*) AS total FROM viagens WHERE') ? [[{ total: 0 }]] : undefined,
    (sql, params) => { if (!sql.startsWith('INSERT INTO viagens')) return undefined; motoristaSalvo = params[3]; return [{ affectedRows: 1 }]; },
    (sql, params) => sql.includes('FROM viagens t JOIN rotas r') ? [[{ Id: params[0], Ativo: 1, SyncVersion: 1,
      RotaId: perfilId, RotaNome: 'Centro', VeiculoId: perfilId, MotoristaId: motoristaSalvo, MotoristaNome: 'Ana',
      HodometroInicial: 100, HodometroFinal: null, Status: 'Aberta' }]] : undefined,
  ] });
  const app = await startServer({ pool });
  try {
    const body = { rotaId: perfilId, veiculoId: perfilId, hodometroInicial: 100 };
    const created = await app.request('POST', '/api/viagens/abrir', { token: tokenFor(manager.Id), body: { ...body, motoristaId: driver.Id } });
    assert.equal(created.status, 201);
    assert.equal(created.body.motorista.id, driver.Id);
    assert.equal(motoristaSalvo, driver.Id);
    const own = await app.request('POST', '/api/viagens/abrir', { token: tokenFor(driver.Id), body });
    assert.equal(own.status, 201);
    assert.equal(own.body.motorista.id, driver.Id);
    const impersonation = await app.request('POST', '/api/viagens/abrir', { token: tokenFor(driver.Id), body: { ...body, motoristaId: manager.Id } });
    assert.equal(impersonation.status, 403);
  } finally { await app.close(); }
});
