import { after, before, test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';

const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'gastosnap-'));
process.env.DB_FILE = path.join(tmp, 'test.db');
process.env.UPLOADS_DIR = path.join(tmp, 'uploads');

const { openDatabase } = await import('../src/db.js');
const { createApp } = await import('../src/app.js');
const { config } = await import('../src/config.js');

let server;
let base;

before(async () => {
  const app = createApp(openDatabase(config.dbFile));
  await new Promise((resolve) => { server = app.listen(0, resolve); });
  base = `http://127.0.0.1:${server.address().port}`;
});

after(() => {
  server.close();
  fs.rmSync(tmp, { recursive: true, force: true });
});

const json = (token, body, method = 'POST') => ({
  method,
  headers: { 'Content-Type': 'application/json', ...(token && { Authorization: `Bearer ${token}` }) },
  body: JSON.stringify(body),
});

async function crearUsuario(correo) {
  await fetch(`${base}/auth/registro`, json(null, { nombre: 'Ana', correo, password: '123456' }));
  const res = await fetch(`${base}/auth/login`, json(null, { correo, password: '123456' }));
  return (await res.json()).token;
}

function gastoForm(campos, conFoto) {
  const form = new FormData();
  for (const [k, v] of Object.entries(campos)) form.append(k, v);
  if (conFoto) form.append('foto', new Blob([Buffer.from('fake-jpeg-bytes')], { type: 'image/jpeg' }), 'recibo.jpg');
  return form;
}

const gastoOk = { descripcion: 'Almuerzo', monto: '45.50', categoria: 'Alimentación', fecha: '2026-01-15' };

test('registro: crea usuario, rechaza duplicado y datos inválidos', async () => {
  let res = await fetch(`${base}/auth/registro`, json(null, { nombre: 'Luis', correo: 'luis@mail.com', password: '123456' }));
  assert.equal(res.status, 201);

  res = await fetch(`${base}/auth/registro`, json(null, { nombre: 'Luis', correo: 'LUIS@mail.com', password: '123456' }));
  assert.equal(res.status, 409);

  res = await fetch(`${base}/auth/registro`, json(null, { nombre: 'X', correo: 'malo', password: '123' }));
  assert.equal(res.status, 422);
});

test('login: credenciales correctas devuelven token; incorrectas 401', async () => {
  let res = await fetch(`${base}/auth/login`, json(null, { correo: 'luis@mail.com', password: '123456' }));
  assert.equal(res.status, 200);
  const body = await res.json();
  assert.ok(body.token);
  assert.equal(body.usuario.nombre, 'Luis');

  res = await fetch(`${base}/auth/login`, json(null, { correo: 'luis@mail.com', password: 'otra-clave' }));
  assert.equal(res.status, 401);
});

test('la contraseña no se guarda en texto plano', async () => {
  const { DatabaseSync } = await import('node:sqlite');
  const db = new DatabaseSync(config.dbFile);
  const fila = db.prepare('SELECT password_hash FROM usuarios WHERE correo = ?').get('luis@mail.com');
  db.close();
  assert.notEqual(fila.password_hash, '123456');
  assert.match(fila.password_hash, /^\$2[aby]\$/);
});

test('gastos exige token válido (401)', async () => {
  assert.equal((await fetch(`${base}/gastos`)).status, 401);
  assert.equal((await fetch(`${base}/gastos`, { headers: { Authorization: 'Bearer basura' } })).status, 401);
});

test('crear gasto < Q100 sin foto, y listar', async () => {
  const token = await crearUsuario('a1@mail.com');
  let res = await fetch(`${base}/gastos`, { method: 'POST', headers: { Authorization: `Bearer ${token}` }, body: gastoForm(gastoOk) });
  assert.equal(res.status, 201);
  const gasto = await res.json();
  assert.equal(gasto.monto, 45.5);
  assert.equal(gasto.fotoUrl, null);
  assert.equal(typeof gasto.id, 'string');

  res = await fetch(`${base}/gastos`, { headers: { Authorization: `Bearer ${token}` } });
  const lista = await res.json();
  assert.equal(lista.length, 1);
});

test('monto >= Q100 exige foto; con foto queda accesible por URL', async () => {
  const token = await crearUsuario('a2@mail.com');
  const campos = { ...gastoOk, monto: '100' };
  let res = await fetch(`${base}/gastos`, { method: 'POST', headers: { Authorization: `Bearer ${token}` }, body: gastoForm(campos) });
  assert.equal(res.status, 422);

  res = await fetch(`${base}/gastos`, { method: 'POST', headers: { Authorization: `Bearer ${token}` }, body: gastoForm(campos, true) });
  assert.equal(res.status, 201);
  const gasto = await res.json();
  assert.match(gasto.fotoUrl, /\/uploads\/.+\.jpg$/);

  const foto = await fetch(gasto.fotoUrl);
  assert.equal(foto.status, 200);
});

test('validaciones de gasto devuelven 422', async () => {
  const token = await crearUsuario('a3@mail.com');
  const casos = [
    { ...gastoOk, descripcion: 'ab' },
    { ...gastoOk, monto: '0' },
    { ...gastoOk, monto: '10.999' },
    { ...gastoOk, categoria: 'Viajes' },
    { ...gastoOk, fecha: '2999-01-01' },
    { ...gastoOk, categoria: 'Otros' },
    { ...gastoOk, nota: 'x'.repeat(151) },
  ];
  for (const caso of casos) {
    const res = await fetch(`${base}/gastos`, { method: 'POST', headers: { Authorization: `Bearer ${token}` }, body: gastoForm(caso) });
    assert.equal(res.status, 422, JSON.stringify(caso));
  }
  const ok = await fetch(`${base}/gastos`, {
    method: 'POST', headers: { Authorization: `Bearer ${token}` }, body: gastoForm({ ...gastoOk, categoria: 'Otros', nota: 'detalle' }),
  });
  assert.equal(ok.status, 201);
});

test('aislamiento: un usuario no ve ni elimina gastos de otro', async () => {
  const tokenA = await crearUsuario('b1@mail.com');
  const tokenB = await crearUsuario('b2@mail.com');
  const creado = await (await fetch(`${base}/gastos`, { method: 'POST', headers: { Authorization: `Bearer ${tokenA}` }, body: gastoForm(gastoOk) })).json();

  assert.equal((await (await fetch(`${base}/gastos`, { headers: { Authorization: `Bearer ${tokenB}` } })).json()).length, 0);
  assert.equal((await fetch(`${base}/gastos/${creado.id}`, { method: 'DELETE', headers: { Authorization: `Bearer ${tokenB}` } })).status, 404);
  assert.equal((await fetch(`${base}/gastos/${creado.id}`, { method: 'DELETE', headers: { Authorization: `Bearer ${tokenA}` } })).status, 204);
  assert.equal((await fetch(`${base}/gastos/${creado.id}`, { method: 'DELETE', headers: { Authorization: `Bearer ${tokenA}` } })).status, 404);
});

test('eliminar un gasto borra también su foto del disco', async () => {
  const token = await crearUsuario('c1@mail.com');
  const gasto = await (await fetch(`${base}/gastos`, {
    method: 'POST', headers: { Authorization: `Bearer ${token}` }, body: gastoForm({ ...gastoOk, monto: '250' }, true),
  })).json();
  const archivo = gasto.fotoUrl.split('/uploads/')[1];
  assert.ok(fs.existsSync(path.join(config.uploadsDir, archivo)));
  await fetch(`${base}/gastos/${gasto.id}`, { method: 'DELETE', headers: { Authorization: `Bearer ${token}` } });
  await new Promise((r) => setTimeout(r, 100));
  assert.ok(!fs.existsSync(path.join(config.uploadsDir, archivo)));
});

test('archivo que no es imagen se rechaza con 422', async () => {
  const token = await crearUsuario('d1@mail.com');
  const form = new FormData();
  for (const [k, v] of Object.entries({ ...gastoOk, monto: '120' })) form.append(k, v);
  form.append('foto', new Blob(['hola'], { type: 'text/plain' }), 'x.txt');
  const res = await fetch(`${base}/gastos`, { method: 'POST', headers: { Authorization: `Bearer ${token}` }, body: form });
  assert.equal(res.status, 422);
});
