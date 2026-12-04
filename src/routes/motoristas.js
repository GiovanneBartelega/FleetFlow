import { randomUUID } from 'node:crypto';
import { Router } from 'express';
import { z } from 'zod';
import { AppError, asyncHandler } from '../errors.js';
import { requireAccess } from '../permissions.js';
import { categoriaCnh, dateOnly, search } from '../schemas.js';
import { likeTerm } from '../sql.js';

const createBody = z.object({
  nome: z.string().trim().min(1, 'Informe o nome.').max(120),
  email: z.string().trim().toLowerCase().email('Informe um e-mail válido.').max(180),
  categoriaCnh: categoriaCnh.nullable().optional(),
  validadeCnh: dateOnly.nullable().optional(),
});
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
    const [perfis] = await pool.query(
      'SELECT Id FROM perfis WHERE Nome = ? AND Ativo = 1', ['OperadorMotorista'],
    );
    if (!perfis.length) throw new AppError(500, 'CONFIG_ERROR', 'Perfil de motorista não encontrado.');
    const id = randomUUID();
    await pool.query(
      `INSERT INTO usuarios (Id, Nome, Email, GoogleSubjectId, PerfilId, Status, CategoriaCnh, ValidadeCnh)
       VALUES (?, ?, ?, ?, ?, 'Ativo', ?, ?)`,
      [id, body.nome, body.email, `pre-${randomUUID()}`, perfis[0].Id, body.categoriaCnh ?? null, body.validadeCnh ?? null],
    );
    res.status(201).json({ id, nome: body.nome, email: body.email, categoriaCnh: body.categoriaCnh ?? null, validadeCnh: body.validadeCnh ?? null });
  }));
  return router;
}
