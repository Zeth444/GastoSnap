import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { Router } from 'express';
import multer from 'multer';
import { config } from '../config.js';
import { HttpError } from '../httpError.js';
import { requireAuth } from '../middleware.js';
import { validarGasto } from '../validation.js';

const EXT_POR_MIME = { 'image/jpeg': '.jpg', 'image/png': '.png', 'image/webp': '.webp' };

export function gastosRoutes(db) {
  const router = Router();
  fs.mkdirSync(config.uploadsDir, { recursive: true });

  const upload = multer({
    storage: multer.diskStorage({
      destination: (_req, _file, cb) => cb(null, config.uploadsDir),
      filename: (_req, file, cb) =>
        cb(null, `${crypto.randomUUID()}${EXT_POR_MIME[file.mimetype] ?? '.jpg'}`),
    }),
    limits: { fileSize: config.maxFotoBytes, files: 1 },
    fileFilter: (_req, file, cb) =>
      EXT_POR_MIME[file.mimetype] ? cb(null, true) : cb(new HttpError(422, 'La foto debe ser JPG, PNG o WEBP')),
  });

  const aDto = (fila, req) => ({
    id: String(fila.id),
    descripcion: fila.descripcion,
    monto: fila.monto_centavos / 100,
    categoria: fila.categoria,
    fecha: fila.fecha,
    nota: fila.nota,
    fotoUrl: fila.foto ? `${req.protocol}://${req.get('host')}/uploads/${fila.foto}` : null,
  });

  const borrarArchivo = (nombre) => {
    if (nombre) fs.rm(path.join(config.uploadsDir, nombre), { force: true }, () => {});
  };

  router.use(requireAuth);

  router.get('/', (req, res) => {
    const filas = db.prepare(
      'SELECT * FROM gastos WHERE usuario_id = ? ORDER BY fecha DESC, id DESC',
    ).all(req.usuarioId);
    res.json(filas.map((f) => aDto(f, req)));
  });

  router.post('/', upload.single('foto'), (req, res) => {
    const archivo = req.file?.filename ?? null;
    const { errores, datos } = validarGasto(req.body, Boolean(archivo));
    if (errores.length) {
      borrarArchivo(archivo);
      throw new HttpError(422, errores[0]);
    }

    const { lastInsertRowid } = db.prepare(`
      INSERT INTO gastos (usuario_id, descripcion, monto_centavos, categoria, fecha, nota, foto)
      VALUES (?, ?, ?, ?, ?, ?, ?)
    `).run(req.usuarioId, datos.descripcion, datos.montoCentavos, datos.categoria, datos.fecha, datos.nota, archivo);

    const fila = db.prepare('SELECT * FROM gastos WHERE id = ?').get(lastInsertRowid);
    res.status(201).json(aDto(fila, req));
  });

  router.delete('/:id', (req, res) => {
    const id = Number(req.params.id);
    const fila = Number.isInteger(id)
      ? db.prepare('SELECT id, foto FROM gastos WHERE id = ? AND usuario_id = ?').get(id, req.usuarioId)
      : undefined;
    if (!fila) throw new HttpError(404, 'Gasto no encontrado');

    db.prepare('DELETE FROM gastos WHERE id = ?').run(fila.id);
    borrarArchivo(fila.foto);
    res.status(204).end();
  });

  return router;
}
