import { CATEGORIAS, FOTO_OBLIGATORIA_DESDE } from './config.js';

const EMAIL_RE = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
const MONTO_RE = /^\d+(\.\d{1,2})?$/;
const FECHA_RE = /^\d{4}-\d{2}-\d{2}$/;

const text = (v) => (typeof v === 'string' ? v.trim() : '');

export function hoyLocal() {
  const d = new Date();
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const dd = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${mm}-${dd}`;
}

function fechaValida(fecha) {
  if (!FECHA_RE.test(fecha)) return false;
  const d = new Date(`${fecha}T00:00:00Z`);
  return !Number.isNaN(d.getTime()) && d.toISOString().slice(0, 10) === fecha;
}

export function validarRegistro(body = {}) {
  const errores = [];
  const nombre = text(body.nombre);
  const correo = text(body.correo).toLowerCase();
  const password = typeof body.password === 'string' ? body.password : '';

  if (!nombre) errores.push('El nombre es obligatorio');
  if (!correo) errores.push('El correo es obligatorio');
  else if (!EMAIL_RE.test(correo)) errores.push('El correo no tiene un formato válido');
  if (password.length < 6) errores.push('La contraseña debe tener mínimo 6 caracteres');

  return { errores, datos: { nombre, correo, password } };
}

export function validarLogin(body = {}) {
  const correo = text(body.correo).toLowerCase();
  const password = typeof body.password === 'string' ? body.password : '';
  const errores = [];
  if (!correo) errores.push('El correo es obligatorio');
  if (!password) errores.push('La contraseña es obligatoria');
  return { errores, datos: { correo, password } };
}

export function validarGasto(body = {}, hayFoto) {
  const errores = [];
  const descripcion = text(body.descripcion);
  const montoTxt = text(String(body.monto ?? '')).replace(',', '.');
  const categoria = text(body.categoria);
  const fecha = text(body.fecha).slice(0, 10);
  const nota = text(body.nota);

  if (descripcion.length < 3 || descripcion.length > 50) {
    errores.push('La descripción es obligatoria (3 a 50 caracteres)');
  }

  let monto = NaN;
  if (!MONTO_RE.test(montoTxt)) {
    errores.push('El monto debe ser un número con máximo 2 decimales');
  } else {
    monto = Number(montoTxt);
    if (monto <= 0) errores.push('El monto debe ser mayor a 0');
  }

  if (!CATEGORIAS.includes(categoria)) {
    errores.push(`La categoría debe ser una de: ${CATEGORIAS.join(', ')}`);
  }

  if (!fechaValida(fecha)) errores.push('La fecha es obligatoria con formato yyyy-MM-dd');
  else if (fecha > hoyLocal()) errores.push('La fecha no puede ser futura');

  if (nota.length > 150) errores.push('La nota admite máximo 150 caracteres');
  if (categoria === 'Otros' && !nota) errores.push('La nota es obligatoria cuando la categoría es Otros');

  if (Number.isFinite(monto) && monto >= FOTO_OBLIGATORIA_DESDE && !hayFoto) {
    errores.push(`La fotografía es obligatoria para montos desde Q${FOTO_OBLIGATORIA_DESDE}.00`);
  }

  return {
    errores,
    datos: {
      descripcion,
      montoCentavos: Number.isFinite(monto) ? Math.round(monto * 100) : 0,
      categoria,
      fecha,
      nota: nota || null,
    },
  };
}
