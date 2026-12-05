# GastoSnap

Aplicación Android para el control de gastos personales con fotografía del recibo.

## Video de demostración

📹 (https://youtu.be/P6jSxfJmDt0)

## Autor

- Zeth_Ra

## Descripción

El usuario puede registrarse, iniciar sesión, registrar gastos con un formulario validado, tomar una fotografía del recibo con la cámara y consultar un listado de sus gastos con el total acumulado y un filtro por categoría.

## Tecnologías

| Parte | Tecnologías |
|App Android |Kotlin, Jetpack Compose (Material 3), Navigation, ViewModel, Retrofit, OkHttp, DataStore, Coil |
| Backend | Node.js, Express, SQLite, JWT, bcrypt |

## Estructura del repositorio

```
GastoSnap/           App Android (Kotlin)
GastoSnap-Backend/   API REST (Node.js + SQLite)
```

## Funcionalidades

- Registro e inicio de sesión con validación por campo y token guardado en el teléfono.
- Formulario de gasto con validaciones: descripción, monto, categoría, fecha no futura y nota condicional (obligatoria si la categoría es Otros).
- Fotografía del recibo con la cámara del dispositivo, permisos, vista previa y opción de volver a tomarla. Es obligatoria para montos desde Q100.00.
- Reducción de tamaño y calidad de la imagen antes de enviarla al servidor.
- Listado de gastos con total acumulado, filtro por categoría y eliminación con confirmación.
- Barra superior con el nombre del usuario y los últimos cuatro dígitos del carné.

## Cómo ejecutarlo

### 1. Backend

Requiere Node.js 22.13 o superior.

```bash
cd GastoSnap-Backend
npm install
npm start
```

El servidor queda en el puerto 3000. La base de datos (`data/gastosnap.db`) y la carpeta de fotos (`uploads/`) se crean automáticamente.

### 2. App Android

1. Abrir la carpeta `GastoSnap` en Android Studio y esperar el Gradle Sync.
2. En `gradle.properties`, configurar:
   ```properties
   apiBaseUrl=http://localhost:3000/
   carnet=TU_CARNET
   ```
3. Con el celular conectado por USB, ejecutar:
   ```bash
   adb reverse tcp:3000 tcp:3000
   ```
4. Ejecutar la app con *Run *.

> Si usas el emulador, `apiBaseUrl` debe ser `http://10.0.2.2:3000/` y no hace falta `adb reverse`.

## Endpoints del backend

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/auth/registro` | Crea un usuario (contraseña cifrada) |
| POST | `/auth/login` | Valida credenciales y devuelve un token |
| POST | `/gastos` | Crea un gasto del usuario autenticado, con foto opcional |
| GET | `/gastos` | Lista los gastos del usuario autenticado |
| DELETE | `/gastos/:id` | Elimina un gasto, solo si pertenece al usuario |

Los endpoints de gastos requieren el encabezado `Authorization: Bearer <token>` y responden con los códigos HTTP correspondientes (401, 404, 422, entre otros). Cada usuario solo puede consultar y eliminar sus propios gastos.
