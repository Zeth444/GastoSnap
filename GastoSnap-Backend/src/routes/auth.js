import { Router } from 'express';
import bcrypt from 'bcryptjs';
import jwt from 'jsonwebtoken';
import { config } from '../config.js';
import { HttpError } from '../httpError.js';
import { validarLogin, validarRegistro } from '../validation.js';

export function authRoutes(db) {
  const router = Router();

  router.post('/registro', (req, res) => {
    const { errores, datos } = validarRegistro(req.body);
    if (errores.length) throw new HttpError(422, errores[0]);

    const existe = db.prepare('SELECT id FROM usuarios WHERE correo = ?').get(datos.correo);
    if (existe) throw new HttpError(409, 'Ya existe una cuenta con ese correo');

    const hash = bcrypt.hashSync(datos.password, 10);
    db.prepare('INSERT INTO usuarios (nombre, correo, password_hash) VALUES (?, ?, ?)')
      .run(datos.nombre, datos.correo, hash);

    res.status(201).json({ mensaje: 'Usuario registrado correctamente' });
  });

  router.post('/login', (req, res) => {
    const { errores, datos } = validarLogin(req.body);
    if (errores.length) throw new HttpError(422, errores[0]);

    const usuario = db.prepare('SELECT id, nombre, correo, password_hash FROM usuarios WHERE correo = ?')
      .get(datos.correo);
    if (!usuario || !bcrypt.compareSync(datos.password, usuario.password_hash)) {
      throw new HttpError(401, 'Correo o contraseña incorrectos');
    }

    const token = jwt.sign({ sub: String(usuario.id) }, config.jwtSecret, { expiresIn: config.jwtExpiresIn });
    res.json({
      token,
      usuario: { id: String(usuario.id), nombre: usuario.nombre, correo: usuario.correo },
    });
  });

  return router;
}
