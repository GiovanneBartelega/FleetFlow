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

test('reativar motorista aplica a CNH informada e preserva identidade, nome e dados não informados', async () => {
  for (const person of [manager, admin]) {
    const original = makeUser({ id: driver.Id, perfil: 'OperadorMotorista', ativo: 0, email: 'ana@exemplo.com', subject: 'google-ana' });
    original.Nome = 'Ana original';
    original.CategoriaCnh = 'D';
    original.ValidadeCnh = '2028-05-01';
    const pool = makeFakePool({ users: [person, original], handlers: [
      (sql, params) => {
        if (!sql.startsWith('UPDATE usuarios SET Ativo = 1')) return undefined;
        assert.deepEqual(params, ['B', '2028-05-01', driver.Id]);
        original.Ativo = 1;
        original.CategoriaCnh = params[0];
        original.ValidadeCnh = params[1];
        return [{ affectedRows: 1 }];
      },
    ] });
    const app = await startServer({ pool });
    try {
      const body = { nome: 'Outro nome informado', email: ' ANA@EXEMPLO.COM ', categoriaCnh: 'B' };
      const response = await app.request('POST', '/api/motoristas', { token: tokenFor(person.Id), body });
      assert.equal(response.status, 200);
      assert.deepEqual(response.body, { id: original.Id, nome: 'Ana original', email: original.Email, categoriaCnh: 'B', validadeCnh: '2028-05-01' });
      assert.equal(original.GoogleSubjectId, 'google-ana');
      assert.equal(original.PerfilNome, 'OperadorMotorista');
      assert.ok(pool.calls.some((c) => c.sql.includes('WHERE u.Email = ? FOR UPDATE')));
      assert.equal(pool.calls.some((c) => c.sql.startsWith('INSERT INTO usuarios')), false);
      const second = await app.request('POST', '/api/motoristas', { token: tokenFor(person.Id), body });
      assert.equal(second.status, 409);
    } finally { await app.close(); }
  }
});

test('reativar motorista com CNH inexistente salva a categoria e validade digitadas', async () => {
  const original = makeUser({ id: driver.Id, perfil: 'OperadorMotorista', ativo: 0, email: 'ana@exemplo.com', subject: 'google-ana' });
  const pool = makeFakePool({ users: [manager, original], handlers: [
    (sql, params) => {
      if (!sql.startsWith('UPDATE usuarios SET Ativo = 1')) return undefined;
      assert.deepEqual(params, ['D', '2029-12-01', driver.Id]);
      [original.CategoriaCnh, original.ValidadeCnh] = params;
      original.Ativo = 1;
      return [{ affectedRows: 1 }];
    },
  ] });
  const app = await startServer({ pool });
  try {
    const response = await app.request('POST', '/api/motoristas', { token: tokenFor(manager.Id), body: {
      nome: 'Ana', email: original.Email, categoriaCnh: 'D', validadeCnh: '2029-12-01',
    } });
    assert.equal(response.status, 200);
    assert.equal(response.body.categoriaCnh, 'D');
    assert.equal(response.body.validadeCnh, '2029-12-01');
    assert.equal(original.GoogleSubjectId, 'google-ana');
  } finally { await app.close(); }
});

test('reativar com campos de CNH vazios preserva informações existentes', async () => {
  const original = makeUser({ id: driver.Id, perfil: 'OperadorMotorista', ativo: 0, email: 'ana@exemplo.com' });
  original.CategoriaCnh = 'D';
  original.ValidadeCnh = '2029-12-01';
  const pool = makeFakePool({ users: [manager, original], handlers: [
    (sql, params) => {
      if (!sql.startsWith('UPDATE usuarios SET Ativo = 1')) return undefined;
      assert.deepEqual(params, ['D', '2029-12-01', driver.Id]);
      return [{ affectedRows: 1 }];
    },
  ] });
  const app = await startServer({ pool });
  try {
    const response = await app.request('POST', '/api/motoristas', { token: tokenFor(manager.Id), body: {
      nome: 'Ana', email: original.Email, categoriaCnh: null, validadeCnh: null,
    } });
    assert.equal(response.status, 200);
    assert.equal(response.body.categoriaCnh, 'D');
    assert.equal(response.body.validadeCnh, '2029-12-01');
  } finally { await app.close(); }
});

test('edição de CNH atualiza, preserva omitidos e permite limpar campo', async () => {
  const original = makeUser({ id: driver.Id, perfil: 'OperadorMotorista', email: 'ana@exemplo.com' });
  original.CategoriaCnh = null;
  original.ValidadeCnh = '2030-01-01';
  const pool = makeFakePool({ users: [manager, admin, original], handlers: [
    (sql, params) => {
      if (!sql.startsWith('UPDATE usuarios SET CategoriaCnh = ?')) return undefined;
      assert.equal(params[2], original.Id);
      [original.CategoriaCnh, original.ValidadeCnh] = params;
      return [{ affectedRows: 1 }];
    },
  ] });
  const app = await startServer({ pool });
  try {
    const url = `/api/motoristas/${original.Id}`;
    const update = await app.request('PATCH', url, { token: tokenFor(manager.Id), body: { categoriaCnh: 'D' } });
    assert.equal(update.status, 200);
    assert.equal(update.body.categoriaCnh, 'D');
    assert.equal(update.body.validadeCnh, '2030-01-01');
    assert.equal(original.CategoriaCnh, 'D');
    const clear = await app.request('PATCH', url, { token: tokenFor(admin.Id), body: { validadeCnh: null } });
    assert.equal(clear.status, 200);
    assert.equal(clear.body.categoriaCnh, 'D');
    assert.equal(clear.body.validadeCnh, null);
    assert.equal(original.ValidadeCnh, null);
  } finally { await app.close(); }
});

test('edição de CNH rejeita perfil sem permissão, dados inválidos e motorista inexistente', async () => {
  const pool = makeFakePool({ users: [manager, driver, financial], handlers: [
    (sql, params) => sql.startsWith('SELECT u.Id, u.Nome, u.Email, u.CategoriaCnh') && sql.includes('WHERE u.Id = ?')
      ? [[...(params[0] === driver.Id ? [{ ...driver }] : [])]] : undefined,
  ] });
  const app = await startServer({ pool });
  try {
    const url = `/api/motoristas/${driver.Id}`;
    for (const person of [driver, financial]) {
      assert.equal((await app.request('PATCH', url, { token: tokenFor(person.Id), body: { categoriaCnh: 'D' } })).status, 403);
    }
    for (const body of [{}, { categoriaCnh: 'Z' }, { validadeCnh: '2028-02-30' }, { nome: 'Outro' }]) {
      assert.equal((await app.request('PATCH', url, { token: tokenFor(manager.Id), body })).status, 400);
    }
    assert.equal((await app.request('PATCH', '/api/motoristas/id-invalido', { token: tokenFor(manager.Id), body: { categoriaCnh: 'D' } })).status, 400);
    assert.equal((await app.request('PATCH', `/api/motoristas/${perfilId}`, { token: tokenFor(manager.Id), body: { categoriaCnh: 'D' } })).status, 404);
    assert.equal(pool.calls.some((c) => c.sql.startsWith('UPDATE usuarios SET CategoriaCnh = ?')), false);
  } finally { await app.close(); }
});

test('reativação não desbloqueia conta bloqueada ou pendente, nem utiliza e-mail de outro perfil', async () => {
  for (const original of [
    makeUser({ id: driver.Id, perfil: 'OperadorMotorista', ativo: 1, email: 'ana@exemplo.com' }),
    makeUser({ id: driver.Id, perfil: 'OperadorMotorista', ativo: 0, status: 'Bloqueado', email: 'ana@exemplo.com' }),
    makeUser({ id: driver.Id, perfil: 'OperadorMotorista', ativo: 0, status: 'AguardandoAprovacao', email: 'ana@exemplo.com' }),
    makeUser({ id: financial.Id, perfil: 'Financeiro', ativo: 0, email: 'ana@exemplo.com' }),
    { ...makeUser({ id: driver.Id, perfil: 'OperadorMotorista', ativo: 0, email: 'ana@exemplo.com' }), PerfilAtivo: 0 },
  ]) {
    const pool = makeFakePool({ users: [manager, original] });
    const app = await startServer({ pool });
    try {
      const response = await app.request('POST', '/api/motoristas', { token: tokenFor(manager.Id), body: { nome: 'Ana', email: original.Email } });
      assert.equal(response.status, 409);
      assert.equal(pool.calls.some((c) => c.sql.startsWith('UPDATE usuarios SET Ativo = 1')), false);
    } finally { await app.close(); }
  }
});

test('cadastro repete após deadlock e não duplica conta criada em paralelo', async () => {
  const original = makeUser({ id: driver.Id, perfil: 'OperadorMotorista', ativo: 1, email: 'ana@exemplo.com' });
  let queries = 0;
  const pool = makeFakePool({ users: [manager], handlers: [
    (sql) => {
      if (!sql.includes('WHERE u.Email = ? FOR UPDATE')) return undefined;
      queries += 1;
      if (queries === 1) {
        const error = new Error('Deadlock');
        error.code = 'ER_LOCK_DEADLOCK';
        throw error;
      }
      return [[original]];
    },
  ] });
  const app = await startServer({ pool });
  try {
    const response = await app.request('POST', '/api/motoristas', { token: tokenFor(manager.Id), body: { nome: 'Ana', email: original.Email } });
    assert.equal(response.status, 409);
    assert.equal(queries, 2);
    assert.equal(pool.calls.some((c) => c.sql.startsWith('INSERT INTO usuarios')), false);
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
    const locks = pool.calls.filter((call) =>
      call.sql.startsWith('SELECT u.Id FROM usuarios u JOIN perfis p') ||
      call.sql.startsWith('SELECT Id FROM usuarios WHERE'));
    assert.equal(locks.length, 2);
    assert.ok(locks.every((call) => call.sql.endsWith('FOR UPDATE')));
  } finally { await app.close(); }
});

test('gestor e administrador podem excluir motorista sem apagar histórico ou manter acesso à conta', async () => {
  for (const person of [manager, admin]) {
    const target = makeUser({ id: driver.Id, perfil: 'OperadorMotorista' });
    const pool = makeFakePool({ users: [person, target], handlers: [
      (sql, params) => sql.startsWith('SELECT u.Id FROM usuarios u JOIN perfis p')
        ? [[...(params[0] === target.Id && target.Ativo ? [{ Id: target.Id }] : [])]] : undefined,
      (sql, params) => {
        if (!sql.startsWith('UPDATE usuarios SET Ativo = 0')) return undefined;
        assert.equal(params[0], target.Id);
        target.Ativo = 0;
        return [{ affectedRows: 1 }];
      },
    ] });
    const app = await startServer({ pool });
    try {
      const response = await app.request('DELETE', `/api/motoristas/${target.Id}`, { token: tokenFor(person.Id) });
      assert.equal(response.status, 204);
      assert.equal(target.Ativo, 0);
      assert.equal((await app.request('GET', '/api/auth/me', { token: tokenFor(target.Id) })).status, 403);
      assert.ok(pool.calls.some((call) => call.sql.startsWith('SELECT u.Id FROM usuarios u JOIN perfis p') && call.sql.endsWith('FOR UPDATE')));
      assert.ok(pool.calls.some((call) => call.sql.startsWith('SELECT Id FROM viagens WHERE MotoristaId') && call.sql.endsWith('FOR UPDATE')));
      assert.equal(pool.calls.some((call) => /^DELETE\s/i.test(call.sql)), false);
    } finally { await app.close(); }
  }
});

test('exclusão não permite motorista em viagem aberta, perfil não autorizado ou id inválido', async () => {
  const pool = makeFakePool({ users: [manager, driver, financial], handlers: [
    (sql, params) => sql.startsWith('SELECT u.Id FROM usuarios u JOIN perfis p')
      ? [[...(params[0] === driver.Id ? [{ Id: driver.Id }] : [])]] : undefined,
    (sql) => sql.startsWith('SELECT Id FROM viagens WHERE MotoristaId') ? [[{ Id: perfilId }]] : undefined,
  ] });
  const app = await startServer({ pool });
  try {
    const activeTrip = await app.request('DELETE', `/api/motoristas/${driver.Id}`, { token: tokenFor(manager.Id) });
    assert.equal(activeTrip.status, 409);
    assert.match(activeTrip.body.error.message, /viagem em andamento/i);
    assert.equal(pool.calls.some((call) => call.sql.startsWith('UPDATE usuarios SET Ativo = 0')), false);
    for (const person of [driver, financial]) {
      assert.equal((await app.request('DELETE', `/api/motoristas/${driver.Id}`, { token: tokenFor(person.Id) })).status, 403);
    }
    assert.equal((await app.request('DELETE', '/api/motoristas/id-invalido', { token: tokenFor(manager.Id) })).status, 400);
    assert.equal((await app.request('DELETE', `/api/motoristas/${perfilId}`, { token: tokenFor(manager.Id) })).status, 404);
  } finally { await app.close(); }
});
