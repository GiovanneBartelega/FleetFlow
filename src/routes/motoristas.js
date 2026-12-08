import { randomUUID } from 'node:crypto';
import { Router } from 'express';
import { z } from 'zod';
import { AppError, asyncHandler } from '../errors.js';
import { requireAccess } from '../permissions.js';
import { categoriaCnh, dateOnly, search, uuid } from '../schemas.js';
import { likeTerm } from '../sql.js';

const createBody = z.object({
  nome: z.string().trim().min(1, 'Informe o nome.').max(120),
  email: z.string().trim().toLowerCase().email('Informe um e-mail válido.').max(180),
  categoriaCnh: categoriaCnh.nullable().optional(),
  validadeCnh: dateOnly.nullable().optional(),
});
const updateCnhBody = z.object({
  categoriaCnh: categoriaCnh.nullable().optional(),
  validadeCnh: dateOnly.nullable().optional(),
}).strict().refine(
  (body) => body.categoriaCnh !== undefined || body.validadeCnh !== undefined,
  { message: 'Informe a categoria ou a validade da CNH.' },
);
const listQuery = z.object({ busca: search.optional() });
const mapMotorista = (row) => ({
  id: row.Id, nome: row.Nome, email: row.Email,
  categoriaCnh: row.CategoriaCnh ?? null, validadeCnh: row.ValidadeCnh ?? null,
});

export function motoristasRouter({ pool }) {
  const router = Router();

  // Apenas dados necessários à seleção; não expõe identificadores Google ou tokens.
  router.get('/', requireAccess('motoristas', 'read'), asyncHandler(async (req, res) => {
    const { busca } = listQuery.parse(req.query);
    const where = busca ? ' AND (u.Nome LIKE ? OR u.Email LIKE ?)' : '';
    const params = busca ? [likeTerm(busca), likeTerm(busca)] : [];
    const [rows] = await pool.query(
      `SELECT u.Id, u.Nome, u.Email, u.CategoriaCnh, u.ValidadeCnh
       FROM usuarios u JOIN perfis p ON p.Id = u.PerfilId
       WHERE u.Ativo = 1 AND u.Status = 'Ativo' AND p.Ativo = 1
         AND p.Nome = 'OperadorMotorista'${where} ORDER BY u.Nome, u.Id`, params,
    );
    res.json({ data: rows.map(mapMotorista) });
  }));

  // O login Google verificado substitui o subject provisório pelo real.
  router.post('/', requireAccess('motoristas', 'write'), asyncHandler(async (req, res) => {
    const body = createBody.parse(req.body);
    let motorista;
    let reativado = false;
    // Com e-mails novos, o bloqueio do índice único pode provocar um
    // deadlock entre dois cadastros simultâneos. Repete a transação derrotada
    // para que a conta já criada seja reconhecida como duplicada.
    for (let attempt = 0; ; attempt += 1) {
      motorista = undefined;
      reativado = false;
      const connection = await pool.getConnection();
      try {
        await connection.beginTransaction();
        // O e-mail é único, inclusive para contas desativadas. Bloquear a
        // conta impede duas solicitações de reativá-la ao mesmo tempo.
        const [existing] = await connection.query(
          `SELECT u.Id, u.Nome, u.Email, u.Ativo, u.Status, u.CategoriaCnh, u.ValidadeCnh,
                  p.Nome AS PerfilNome, p.Ativo AS PerfilAtivo
           FROM usuarios u JOIN perfis p ON p.Id = u.PerfilId
           WHERE u.Email = ? FOR UPDATE`, [body.email],
        );
        if (existing.length) {
          const previous = existing[0];
          if (Number(previous.Ativo) !== 0 || previous.PerfilNome !== 'OperadorMotorista'
              || Number(previous.PerfilAtivo) !== 1 || previous.Status !== 'Ativo') {
            throw new AppError(409, 'EMAIL_IN_USE', 'Este e-mail já está em uso ou a conta não pode ser reativada.');
          }
          // Preserva a identidade e o nome no histórico. Os dados de CNH
          // informados no formulário substituem os antigos; campos não
          // preenchidos não apagam informações já cadastradas.
          const categoria = body.categoriaCnh ?? previous.CategoriaCnh ?? null;
          const validade = body.validadeCnh ?? previous.ValidadeCnh ?? null;
          await connection.query(
            'UPDATE usuarios SET Ativo = 1, CategoriaCnh = ?, ValidadeCnh = ? WHERE Id = ? AND Ativo = 0',
            [categoria, validade, previous.Id],
          );
          motorista = { id: previous.Id, nome: previous.Nome, email: previous.Email, categoriaCnh: categoria, validadeCnh: validade };
          reativado = true;
        } else {
          const [perfis] = await connection.query(
            'SELECT Id FROM perfis WHERE Nome = ? AND Ativo = 1', ['OperadorMotorista'],
          );
          if (!perfis.length) throw new AppError(500, 'CONFIG_ERROR', 'Perfil de motorista não encontrado.');
          const id = randomUUID();
          await connection.query(
            `INSERT INTO usuarios (Id, Nome, Email, GoogleSubjectId, PerfilId, Status, CategoriaCnh, ValidadeCnh)
             VALUES (?, ?, ?, ?, ?, 'Ativo', ?, ?)`,
            [id, body.nome, body.email, `pre-${randomUUID()}`, perfis[0].Id, body.categoriaCnh ?? null, body.validadeCnh ?? null],
          );
          motorista = { id, nome: body.nome, email: body.email, categoriaCnh: body.categoriaCnh ?? null, validadeCnh: body.validadeCnh ?? null };
        }
        await connection.commit();
        break;
      } catch (error) {
        await connection.rollback();
        if (error.code === 'ER_LOCK_DEADLOCK' && attempt < 2) continue;
        throw error;
      } finally {
        connection.release();
      }
    }
    res.status(reativado ? 200 : 201).json(motorista);
  }));

  // Permite corrigir a CNH de um motorista existente sem excluir a conta.
  router.patch('/:id', requireAccess('motoristas', 'write'), asyncHandler(async (req, res) => {
    const id = uuid.parse(req.params.id);
    const body = updateCnhBody.parse(req.body);
    const connection = await pool.getConnection();
    let motorista;
    try {
      await connection.beginTransaction();
      const [rows] = await connection.query(
        `SELECT u.Id, u.Nome, u.Email, u.CategoriaCnh, u.ValidadeCnh
         FROM usuarios u JOIN perfis p ON p.Id = u.PerfilId
         WHERE u.Id = ? AND u.Ativo = 1 AND u.Status = 'Ativo'
           AND p.Ativo = 1 AND p.Nome = 'OperadorMotorista' FOR UPDATE`, [id],
      );
      if (!rows.length) throw new AppError(404, 'NOT_FOUND', 'Motorista não encontrado ou inativo.');
      const row = rows[0];
      const categoria = body.categoriaCnh === undefined ? row.CategoriaCnh ?? null : body.categoriaCnh;
      const validade = body.validadeCnh === undefined ? row.ValidadeCnh ?? null : body.validadeCnh;
      await connection.query(
        'UPDATE usuarios SET CategoriaCnh = ?, ValidadeCnh = ? WHERE Id = ? AND Ativo = 1',
        [categoria, validade, id],
      );
      motorista = { id: row.Id, nome: row.Nome, email: row.Email, categoriaCnh: categoria, validadeCnh: validade };
      await connection.commit();
    } catch (error) {
      await connection.rollback();
      throw error;
    } finally {
      connection.release();
    }
    res.json(motorista);
  }));

  // O motorista é um usuário: desativá-lo também impede novos acessos e
  // mantém a referência das viagens e demais registros históricos.
  router.delete('/:id', requireAccess('motoristas', 'write'), asyncHandler(async (req, res) => {
    const id = uuid.parse(req.params.id);
    const connection = await pool.getConnection();
    try {
      await connection.beginTransaction();
      // A abertura de viagem bloqueia a mesma conta antes de atribuí-la.
      const [motoristas] = await connection.query(
        `SELECT u.Id FROM usuarios u JOIN perfis p ON p.Id = u.PerfilId
         WHERE u.Id = ? AND u.Ativo = 1 AND p.Nome = 'OperadorMotorista' FOR UPDATE`, [id],
      );
      if (!motoristas.length) throw new AppError(404, 'NOT_FOUND', 'Motorista não encontrado ou já excluído.');

      const [viagens] = await connection.query(
        "SELECT Id FROM viagens WHERE MotoristaId = ? AND Ativo = 1 AND Status = 'Aberta' LIMIT 1 FOR UPDATE", [id],
      );
      if (viagens.length) {
        throw new AppError(409, 'OPEN_TRIP_EXISTS', 'Encerre a viagem em andamento antes de excluir este motorista.');
      }

      await connection.query('UPDATE usuarios SET Ativo = 0 WHERE Id = ? AND Ativo = 1', [id]);
      await connection.commit();
    } catch (error) {
      await connection.rollback();
      throw error;
    } finally {
      connection.release();
    }
    res.status(204).end();
  }));
  return router;
}
