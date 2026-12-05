import express from 'express';
import multer from 'multer';
import { config } from './config.js';
import { HttpError } from './httpError.js';
import { authRoutes } from './routes/auth.js';
import { gastosRoutes } from './routes/gastos.js';

export function createApp(db) {
  const app = express();

  app.use(express.json({ limit: '100kb' }));
  app.use('/uploads', express.static(config.uploadsDir, { fallthrough: false, index: false }));

  app.get('/', (_req, res) => res.json({ servicio: 'GastoSnap API', estado: 'ok' }));
  app.use('/auth', authRoutes(db));
  app.use('/gastos', gastosRoutes(db));

  app.use((_req, _res, next) => next(new HttpError(404, 'Ruta no encontrada')));

  // eslint-disable-next-line no-unused-vars
  app.use((err, _req, res, _next) => {
    if (err instanceof HttpError) return res.status(err.status).json({ mensaje: err.message });
    if (err instanceof multer.MulterError) {
      const mensaje = err.code === 'LIMIT_FILE_SIZE' ? 'La foto supera el tamaño máximo de 5 MB' : 'Archivo no válido';
      return res.status(422).json({ mensaje });
    }
    if (err.type === 'entity.parse.failed') return res.status(400).json({ mensaje: 'JSON inválido' });
    if (err.status === 404) return res.status(404).json({ mensaje: 'Recurso no encontrado' });
    console.error(err);
    return res.status(500).json({ mensaje: 'Error interno del servidor' });
  });

  return app;
}
