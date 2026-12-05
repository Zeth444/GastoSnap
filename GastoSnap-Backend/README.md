# GastoSnap Backend

API REST con Node.js + Express + **SQLite** (módulo integrado `node:sqlite`: no requiere instalar ni compilar nada extra).

## Requisitos
- Node.js **22.13 o superior** (recomendado: la versión LTS actual).

## Iniciar
```bash
npm install
npm start
```
Al arrancar muestra las URLs a usar en la app:
- Emulador Android: `http://10.0.2.2:3000/`
- Dispositivo físico (mismo Wi-Fi que tu PC): `http://IP-DE-TU-PC:3000/` (se imprime en consola)

Pon esa URL en `apiBaseUrl` dentro de `gradle.properties` de la app Android.
En Windows, si el celular no conecta, permite Node.js en el Firewall (red privada).

## Datos
- Base de datos: `data/gastosnap.db` (se crea sola).
- Fotos: carpeta `uploads/`, accesibles en `http://host:3000/uploads/<archivo>`.
- Para empezar de cero: detén el servidor y borra `data/` y `uploads/*`.

## Variables de entorno (opcionales)
`PORT` (3000) · `JWT_SECRET` · `DB_FILE` · `UPLOADS_DIR`

## Endpoints
Errores: `{ "mensaje": "..." }`. Rutas de gastos: `Authorization: Bearer <token>`.

| Método | Ruta | Respuestas |
|---|---|---|
| POST | `/auth/registro` | 201 · 409 correo repetido · 422 datos inválidos |
| POST | `/auth/login` | 200 `{token, usuario}` · 401 · 422 |
| POST | `/gastos` (multipart: descripcion, monto, categoria, fecha, nota?, foto?) | 201 · 401 · 422 |
| GET | `/gastos` | 200 (solo del usuario) · 401 |
| DELETE | `/gastos/:id` | 204 · 401 · 404 (no existe o no es tuyo) |

Reglas validadas en servidor: descripción 3–50, monto > 0 con máx. 2 decimales, categoría válida,
fecha no futura, nota ≤ 150 (obligatoria si la categoría es Otros), foto obligatoria si monto ≥ Q100.00
(JPG/PNG/WEBP, máx. 5 MB). Contraseñas con bcrypt; token JWT de 7 días.

## Pruebas
`npm test` (10 pruebas de integración: auth, validaciones, aislamiento por usuario, fotos).
