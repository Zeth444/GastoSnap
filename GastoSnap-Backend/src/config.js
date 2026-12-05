import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');

export const config = {
  port: Number(process.env.PORT) || 3000,
  jwtSecret: process.env.JWT_SECRET || 'gastosnap-secreto-de-desarrollo-cambiar',
  jwtExpiresIn: '7d',
  dbFile: process.env.DB_FILE || path.join(root, 'data', 'gastosnap.db'),
  uploadsDir: process.env.UPLOADS_DIR || path.join(root, 'uploads'),
  maxFotoBytes: 5 * 1024 * 1024,
};

export const CATEGORIAS = ['Alimentación', 'Transporte', 'Servicios', 'Entretenimiento', 'Otros'];
export const FOTO_OBLIGATORIA_DESDE = 100;
