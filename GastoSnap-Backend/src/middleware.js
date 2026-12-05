import jwt from 'jsonwebtoken';
import { config } from './config.js';
import { HttpError } from './httpError.js';

export function requireAuth(req, _res, next) {
  const header = req.get('Authorization') || '';
  const [scheme, token] = header.split(' ');
  if (scheme !== 'Bearer' || !token) throw new HttpError(401, 'Token requerido');
  try {
    const payload = jwt.verify(token, config.jwtSecret);
    req.usuarioId = Number(payload.sub);
    next();
  } catch {
    throw new HttpError(401, 'Token inválido o expirado');
  }
}
