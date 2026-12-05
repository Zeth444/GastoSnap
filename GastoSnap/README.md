# GastoSnap (Android / Kotlin)

Control de gastos personales con foto del recibo. Kotlin + Jetpack Compose (Material 3).

## Requisitos
- Android Studio más reciente (con Android SDK Platform 37 instalado) y JDK 17+ (incluido en Android Studio).
- Backend GastoSnap en ejecución (proyecto aparte).

## Configuración (`gradle.properties`)
| Propiedad | Descripción |
|---|---|
| `apiBaseUrl` | URL del backend. Emulador: `http://10.0.2.2:3000/`. Dispositivo físico: `http://IP-LAN-DE-TU-PC:3000/` |
| `carnet` | Tu carné; la barra superior muestra los últimos 4 dígitos |

## Ejecutar
1. Abrir la carpeta en Android Studio y esperar el Gradle Sync.
2. Ajustar `carnet` y `apiBaseUrl`.
3. Run ▶ sobre un emulador con cámara o un dispositivo físico.

## Stack
Compose + Navigation (rutas tipadas) · ViewModel + StateFlow · Retrofit 3 + OkHttp 5 + kotlinx.serialization ·
DataStore (token) · Coil 3 (imágenes) · Cámara: `ActivityResultContracts.TakePicture` + permiso `CAMERA`.

## Equivalencias con el enunciado original (Ionic)
| Ionic | Esta app |
|---|---|
| Guard | Redirección según sesión en `AppNavigation` (también al recibir 401) |
| Capacitor Preferences | DataStore Preferences |
| HttpInterceptor | Interceptor de OkHttp (`NetworkModule`) |
| ion-toast / ion-loading / ion-alert | Snackbar / `LoadingDialog` / `AlertDialog` |
| ion-chip / ion-fab / ion-select | `AssistChip` / `FloatingActionButton` / `DropdownField` |
| Color primario propio | `ui/theme/Color.kt` (verde, sin color dinámico) |

## Contrato del backend (a implementar)
Errores: JSON `{ "mensaje": "..." }`. Rutas protegidas: `Authorization: Bearer <token>`.

| Método | Ruta | Entrada | Respuesta |
|---|---|---|---|
| POST | `/auth/registro` | JSON `{nombre, correo, password}` | 201 (cuerpo libre) · 409 correo repetido · 422 inválido |
| POST | `/auth/login` | JSON `{correo, password}` | 200 `{token, usuario:{id,nombre,correo}}` · 401 |
| POST | `/gastos` | multipart: `descripcion, monto, categoria, fecha (yyyy-MM-dd), nota?, foto?` | 201 gasto · 401 · 422 |
| GET | `/gastos` | — | 200 `[gasto]` del usuario · 401 |
| DELETE | `/gastos/{id}` | — | 204 · 401 · 404 |

`gasto` = `{ id (string), descripcion, monto (número), categoria, fecha, nota?, fotoUrl? }`.
`fotoUrl` puede ser absoluta o relativa (`/uploads/x.jpg`); se resuelve contra `apiBaseUrl`.

## Pruebas unitarias
`./gradlew testDebugUnitTest` (validadores y formateadores).
