# Contexto del Backend y Sistema Visual — Onclick Android (`com.onclick.app`)

Documento de referencia generado mediante lectura directa del backend Laravel (`C:\Users\jorge\Prueba Sonar\Onclick`) y del frontend web modular (`C:\Users\jorge\Prueba Sonar\onclick-web`), **sin modificar ningún archivo de ambos proyectos** y **sin leer ni exponer secretos (`.env`, credenciales de Aiven ni `GAS_MAIL_SECRET`)**.

> **Regla arquitectónica:** la app Android (Kotlin + Jetpack Compose) se comunica **únicamente con la API REST de Laravel** mediante HTTPS/HTTP + JSON + Bearer Token (Sanctum). Nunca se conecta directo a MySQL.

---

## 1. Estructura, metodología y formato de respuestas JSON

### 1.1 Arquitectura del ecosistema
- **Backend (`Onclick`):** Laravel `^11.0`, PHP `^8.2` (imagen Docker `php:8.3-apache`), Laravel Sanctum `^4.0`, Laravel Breeze `^2.1` (para vistas web Blade).
  - Separación en capas:
    - **Rutas API:** `routes/api.php` (prefijo automático `/api` configurado en `bootstrap/app.php`).
    - **Controladores API:** `app/Http/Controllers/Api/` (`ApiAuthController`, `ApiCatalogController`, `ApiReservaController`, `ApiAdminController`).
    - **Servicios de dominio:**
      - `app/Services/AuthVerificationService.php` — validación de credenciales, generación/envío y consumo de códigos OTP de 6 dígitos (TTL 10 min) y restablecimiento de contraseña.
      - `app/Services/ReservaService.php` — disponibilidad diaria por bloques de 1 hora (`06:00` a `22:00`), creación transaccional con `lockForUpdate()`, cálculo de total, generación de comprobante (`ONC-YYYYMMDD-XXXXX`), registro simultáneo en `pagos` y `facturas`, simulación de pago y cancelación lógica.
    - **Middleware:** `app/Http/Middleware/CheckRole.php` (alias `role` en `bootstrap/app.php`), más `auth:sanctum`.
    - **Correo OTP:** `app/Mail/CodigoVerificacionMail.php` + transporte personalizado `app/Mail/Transport/GasTransport.php` (envío HTTPS síncrono vía Web App de Google Apps Script; la URL y el secreto viven solo en el servidor).
    - **Proxies/HTTPS:** `trustProxies(at: '*')` en `bootstrap/app.php` y `URL::forceScheme('https')` cuando `APP_ENV=production` (`AppServiceProvider.php`).
  - **Despliegue:** `Dockerfile` + `docker/entrypoint.sh` (Apache escuchando en `$PORT`, por defecto `10000` en Render; ejecuta `php artisan migrate --force` solo si `RUN_MIGRATIONS=true`).
- **Frontend web (`onclick-web`):** referencia modular ES6+ (`services/`, `controllers/`, `utils/`, `config/constants.js`) con convenciones ISO/IEC 25010 (fiabilidad/usabilidad), ISO/IEC 27001 (seguridad, roles, Bearer Token) e ISO/IEC 29119.
- **CORS:** `config/cors.php` habilita `api/*` con orígenes, métodos y headers `*`, y `supports_credentials = false` (autenticación stateless por Bearer Token).

### 1.2 Desfase importante entre `onclick-web/docs/api-contract.md` y la API real
El archivo `onclick-web/docs/api-contract.md` y `onclick-web/js/services/*.js` describen un contrato **preliminar** que **no coincide** con lo implementado actualmente en Laravel:

| Aspecto | `onclick-web` (preliminar) | API real Laravel (`routes/api.php`) |
| :--- | :--- | :--- |
| Prefijo de auth | `/auth/login`, `/auth/register`, `/auth/logout`, `/auth/me` | `/login`, `/register`, `/logout`, `/me` (y alias `/user`) |
| 2FA / OTP | No contemplado (login devuelve `token` directo) | Obligatorio: `POST /login` envía OTP y `POST /verify-2fa` entrega `token` |
| Mis reservas | `GET /reservas/mias` | `GET /reservas` |
| Roles | `cliente` / `admin` | `Usuario` / `Administrador` |
| Campos de reserva | `fecha`, `hora_inicio`, `hora_fin`, `duracion_horas`, `total_pagar`, `estado_pago` | `fecha_reserva` (ISO-8601), `duracion`, `total_precio`, `estado`, objeto anidado `pago` |
| Rutas admin extra | `/admin/dashboard`, `/admin/reservas`, `/admin/pagos`, `/admin/usuarios/{id}/estado`, `/admin/canchas/{id}/estado` | **No existen** aún en `routes/api.php` |
| Endpoints públicos | Solo `/auth/*` | `/health`, `/register`, `/login`, `/verify-2fa`, `/forgot-password`, `/reset-password-code` |

> **Para Android, la fuente de verdad es siempre `routes/api.php` y los controladores en `app/Http/Controllers/Api/`.**

### 1.3 Headers y formato de respuestas JSON
Headers obligatorios en todas las peticiones:
```http
Accept: application/json
Content-Type: application/json
Authorization: Bearer <sanctum_plain_text_token>   # Solo endpoints protegidos
```

Patrones reales de respuesta:
- **Listados (colecciones):** envueltos en `{ "data": [ ... ] }`.
- **Creación / actualización de recursos:** `{ "message": "...", "data": { ... } }` (excepto `POST /register` y `GET /me`, que devuelven `{ "message"?: "...", "user": { ... } }`).
- **Disponibilidad (`GET /canchas/{id}/disponibilidad`):** objeto plano en la raíz (`cancha_id`, `cancha_nombre`, `sede`, `precio_hora`, `fecha`, `bloques`, `available_slots`).
- **Auth (`POST /verify-2fa`):** `{ "message", "token", "token_type": "Bearer", "role", "user" }`.
- **Validación Laravel (`422 Unprocessable Entity`):**
  ```json
  {
    "message": "The ... field is required.",
    "errors": {
      "campo": ["Mensaje de error 1"]
    }
  }
  ```
- **Error de negocio / conflicto al reservar (`409` o `422` en `POST /reservas`):**
  ```json
  {
    "code": "BOOKING_SLOT_CONFLICT",
    "message": "El bloque 18:00 - 19:00 ya está ocupado para Cancha ...",
    "available_slots": [
      { "hora_inicio": "17:00", "hora_fin": "18:00" }
    ]
  }
  ```
  (Si es error de validación de horario/duración/pasado en `ReservaService`, `status = 422` y `code = "BOOKING_VALIDATION_ERROR"`.)
- **Errores HTTP estándar:**
  - `401` — credenciales inválidas, cuenta desactivada o token Sanctum ausente/inválido (`{ "message": "..." }`).
  - `403` — rol insuficiente (`CheckRole`) o intento de cancelar una reserva ajena (`{ "message": "..." }`).
  - `404` — recurso no encontrado (`findOrFail` o correo no registrado en `/forgot-password`).
  - `409` — conflicto de horario al reservar o reserva ya cancelada.
  - `422` — validación de campos, código OTP inválido/expirado, o regla de negocio incumplida.
  - `500` — error interno del servidor.

- **Convenciones de formato de datos:**
  - Moneda: pesos colombianos (`COP`), locale `es-CO`, precios de cancha como enteros (`85000`), totales/montos como `float`/decimal de 2 posiciones.
  - Fechas en peticiones: `YYYY-MM-DD`; horas exactas en punto: `HH:00` (minutos y segundos deben ser `00`).
  - Fechas en respuestas: ISO-8601 (`toIso8601String()`, ej. `2026-12-05T19:00:00-05:00` o con `Z` según `APP_TIMEZONE`).
  - Horario operativo global de reservas: **`06:00` a `22:00`** (constantes `ReservaService::OPENING_HOUR` y `CLOSING_HOUR`).

---

## 2. Colores, tipografías y estilo visual

En el repositorio conviven **dos paletas verdes hermanas** (ambas de la identidad Onclick). Se documentan ambas para unificarlas en `Color.kt` / `Theme.kt`:

### 2.1 Paleta de `onclick-web/css/app.css` y correo OTP (`codigo-verificacion.blade.php`)
| Token | Hex | Uso |
| :--- | :--- | :--- |
| `--onclick-primary` | `#1B5E20` | Color principal, botones primarios, slot seleccionado, borde KPI principal, header correo OTP |
| `--onclick-primary-hover` | `#144A18` | Estado hover/focus de botón primario |
| Navbar gradient start | `#123C16` | Inicio del degradado de navbar (`135deg, #123c16 → #1b5e20`) |
| `--onclick-accent` | `#F9A825` | Badge de marca `ONCLICK`, KPI de canchas |
| Accent text | `#122114` | Texto sobre `--onclick-accent` |
| `--onclick-surface` | `#F4F7F5` | Fondo general de pantalla |
| Surface tint (soft green) | `#E8F5E9` | Hover de slots, caja OTP, fondo radial auth |
| `--onclick-card-border` | `#DCE5DF` | Bordes de cards |
| Slot border | `#CBD8CF` | Borde de bloques horarios disponibles |
| Text primary | `#1F2933` | Texto principal |
| `--onclick-muted` | `#5F6F65` | Texto secundario / indicador de sincronización |
| `--onclick-danger` | `#C62828` | Error / cancelar / peligro |
| Sync dot / success | `#2E7D32` | Punto indicador de sincronización activa |
| KPI revenue | `#0277BD` | Borde KPI ingresos |
| KPI pending | `#EF6C00` | Borde KPI pagos pendientes |
| Slot blocked bg / border / text | `#ECEFF1` / `#CFD8DC` / `#78909C` | Bloque ocupado o pasado (con tachado) |
| Slot maintenance bg / border / text | `#FFF3E0` / `#FFCC80` / `#E65100` | Bloque en mantenimiento |

### 2.2 Paleta del sitio Laravel (`public/css/style.css` y `resources/views/admin/layouts/app.blade.php`)
| Token | Hex | Uso |
| :--- | :--- | :--- |
| `--btn-brand-bg` / navbar / hero | `#3B5D50` | Verde pizarra principal del portal público y cabecera admin |
| `--btn-brand-hover` | `#314D43` | Hover de botón principal |
| `--btn-brand-active` | `#284037` | Estado activo/presionado |
| Soft bg | `rgba(59, 93, 80, 0.12)` | Fondo hover de botones outline |
| Focus ring | `rgba(59, 93, 80, 0.28)` | Anillo de foco |
| Accent amarillo (`btn-secondary` / subrayado nav) | `#F9BF29` (hover `#F8B810`) | Acento secundario |
| Fondo body público | `#EFF2F1` | Fondo general |
| Texto título / body | `#2F2F2F` / `#6A6A6A` | Títulos y texto descriptivo |
| Danger outline / hover | `#B91C1C` / `#DC2626` | Acciones destructivas |
| Disabled primary | `#6B887D` | Botón deshabilitado |
| Auth Breeze (`resources/views/layouts/*.blade.php`) | Tailwind `bg-gray-100` / dark `bg-gray-900`, card `bg-white` / `bg-gray-800`, alerta warning `amber-50` / `amber-300` / `amber-800` | Vistas de auth web |

### 2.3 Tipografías
- **`onclick-web/css/app.css`:** stack nativo del sistema (`system-ui, -apple-system, "Segoe UI", Roboto, sans-serif`).
- **Laravel público (`public/css/style.css`):** `Inter` (pesos `400, 500, 600, 700, 800`), body `14px`, line-height `28px`, hero H1 hasta `54px` (`700`).
- **Laravel Breeze / Auth (`resources/views/layouts/app.blade.php`, `tailwind.config.js`):** `Figtree` (pesos `400, 500, 600`).
- **Panel Admin (`resources/views/admin/layouts/app.blade.php`):** `Lato` (pesos `300, 400, 700, 900`).
- **Recomendación Compose:** `Roboto` (nativo Android) o fuente empaquetada `Inter` si se busca paridad visual exacta con el portal principal.

### 2.4 Estilo visual y componentes
- **Forma de botones:**
  - Laravel público y admin: **pill** (`border-radius: 9999px`), `font-weight: 600`, botones outline con borde `1.5px` sólido.
  - `onclick-web`: cards elevadas con `border-radius: 0.85rem` (~`14dp`), sombra suave verdosa `rgba(18, 60, 22, 0.06)`, slots con `0.65rem` (~`10dp`), inputs/tablas redondeadas.
- **Estados visuales de bloques horarios:**
  - `disponible`: fondo blanco `#FFFFFF`, borde `#CBD8CF`.
  - seleccionado: fondo primario sólido, texto blanco.
  - `reservado` / `pasado`: gris `#ECEFF1`, texto `#78909C`, **tachado** (`line-through`), deshabilitado.
  - `mantenimiento`: ámbar claro `#FFF3E0`, borde `#FFCC80`, texto `#E65100`, deshabilitado.
- **Marca / assets existentes en `Onclick/public/img/`:** `logo_sinfondo.png`, `logo-removebg-preview.png`, y fotos de sedes/canchas servidas desde `/img/<nombre_archivo>`.
- **Slogan / copy de marca:** `ONCLICK` — `"Sintéticas a un click"` (cali, Popayán, Bogotá y Medellín).

---

## 3. Endpoints reales de `routes/api.php`

**Prefijo base:** `<BASE_URL>/api`  
**Total:** 18 endpoints (6 públicos + 9 protegidos `auth:sanctum` + 7 exclusivos `auth:sanctum` + `role:Administrador` — nota: `/user` y `/me` comparten handler).

### 3.1 Salud / Públicos

| Método | Ruta | Auth | Request (body / query) | Respuesta principal |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Pública | — | `200`: `{ status: "ok", app: "Onclick API", version: "1.0", timestamp }` |
| `POST` | `/api/register` | Pública | JSON: `name` (req, str, max 255), `senombre` (null, str, max 255), `apellido` (req, str, max 255), `seapellido` (null, str, max 255), `telefono` (req, str, max 30), `direccion` (req, str, max 255), `municipio_id` (req, int, `exists:municipios,id`), `email` (req, lowercase, email, unique), `password` (req, `confirmed`, min 8 + mayús + minús + número), `password_confirmation` (req) | `201`: `{ message, user }` (siempre asigna rol `Usuario`, `activo: true`) |
| `POST` | `/api/login` | Pública | JSON: `email` (req, email), `password` (req, str) | `200`: `{ requires_2fa: true, message, mail_sent, email, expires_in_minutes: 10 }` · `401` si credenciales inválidas o cuenta inactiva |
| `POST` | `/api/verify-2fa` | Pública | JSON: `email` (req, email), `code` (req, exacto 6 dígitos), `device_name` (null, str, max 100; default `"api-client"`) | `200`: `{ message, token, token_type: "Bearer", role, user }` · `401` usuario inexistente/inactivo · `422` código inválido/expirado/usado |
| `POST` | `/api/forgot-password` | Pública | JSON: `email` (req, email) | `200`: `{ message, mail_sent, expires_in_minutes: 10 }` · `404` si no existe el correo |
| `POST` | `/api/reset-password-code` | Pública | JSON: `email` (req, email), `code` (req, exacto 6 dígitos), `password` (req, `confirmed`, min 8 + mayús + minús + número), `password_confirmation` (req) | `200`: `{ message }` · `422` si código inválido/expirado |

**Estructura del objeto `user` (`formatUser` en `ApiAuthController`):**
```json
{
  "id": 1,
  "name": "Carlos",
  "senombre": "",
  "apellido": "Pérez",
  "seapellido": "",
  "telefono": "3001234567",
  "direccion": "Calle 1 # 2-3",
  "email": "carlos@ejemplo.com",
  "municipio_id": 1,
  "role": "Usuario",
  "activo": true
}
```

### 3.2 Protegidos (`auth:sanctum` — `Usuario` y `Administrador`)

| Método | Ruta | Auth | Request (body / query) | Respuesta principal |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/logout` | Sanctum | — | `200`: `{ message: "Sesión cerrada correctamente." }` (revoca solo el `currentAccessToken`) |
| `GET` | `/api/user` | Sanctum | — | `200`: `{ user }` (alias de `/api/me`) |
| `GET` | `/api/me` | Sanctum | — | `200`: `{ user }` (carga `tipoPersona` y `municipio.departamento`, aunque `formatUser` no serializa sus nombres) |
| `GET` | `/api/centros-deportivos` | Sanctum | Query opc: `ciudad` (nombre exacto de municipio), `municipio_id` (int), `include_inactive` (bool, solo surte efecto si es `Administrador`) | `200`: `{ data: [ { id, nombre, direccion, telefono, numero_canchas, descripcion, parqueadero, municipio_id, ciudad, departamento, imagen_url, activo } ] }` |
| `GET` | `/api/canchas` | Sanctum | Query opc: `centro_deportivo_id` (int), `ciudad` (str), `include_inactive` (bool, solo `Administrador`) | `200`: `{ data: [ { id, centro_deportivo_id, sede, ciudad, nombre, precio, descripcion, imagen_url, activo } ] }` |
| `GET` | `/api/canchas/{id}/disponibilidad` | Sanctum | Query opc: `fecha` (`YYYY-MM-DD`, default hoy), `duracion` (int `1..6`, default `1`) | `200`: `{ cancha_id, cancha_nombre, sede, precio_hora, fecha, bloques: [{ hora_inicio, hora_fin, estado, motivo_bloqueo }], available_slots: [{ hora_inicio, hora_fin }] }` |
| `GET` | `/api/reservas` | Sanctum | Query opc: `estado`, `fecha` (`YYYY-MM-DD`), `cancha_id` (int). Si no es admin, filtra por `user_id = me.id OR email_cliente = me.email` | `200`: `{ data: [ reserva ] }` ordenadas por `latest('fecha_reserva')` |
| `POST` | `/api/reservas` | Sanctum | JSON: `cancha_id` (req, int, exists), `fecha` (null, `Y-m-d`), `hora_inicio` (null, regex `^([01]\d\|2[0-3]):00$`), `fecha_reserva` (req si faltan `fecha` y `hora_inicio`, date), `duracion` (req, int `1..6`), opc: `nombre_cliente`, `telefono_cliente`, `email_cliente` (si se omiten se toman del usuario autenticado), `metodo_pago` (default `"Efectivo"`; valores reconocidos: `Nequi`, `Daviplata`, `PSE`, `Tarjeta`, `Efectivo`), `referencia_pago` (null, str, max 100) | `201`: `{ message, data: reserva }` · `409` conflicto horario / mantenimiento (`BOOKING_SLOT_CONFLICT` + `available_slots`) · `422` validación (`BOOKING_VALIDATION_ERROR` + `available_slots`) |
| `PATCH` | `/api/reservas/{id}/cancelar` | Sanctum (propietario o Admin) | JSON: `motivo` (req, str, min 5, max 255) | `200`: `{ message, data: reserva }` · `403` no propietario · `409` ya cancelada |

**Regla clave de pago en `POST /api/reservas`:**
- Métodos digitales (`Nequi`, `Daviplata`, `PSE`, `Tarjeta`): crean `pago` con `estado = "Pagado"` (simulado), `codigo_transaccion = "TXN-YYYYMMDD-XXXXXX"` y `fecha_pago = now()`.
- `Efectivo` (o cualquier otro texto): crea `pago` con `estado = "Pendiente"`, sin `codigo_transaccion` ni `fecha_pago`.

**Estructura del objeto `reserva` (`formatReserva` en `ApiReservaController`):**
```json
{
  "id": 204,
  "codigo_comprobante": "ONC-20261205-AB12C",
  "cancha_id": 3,
  "cancha_nombre": "Cancha San Fernando F5",
  "sede": "Estadio Olímpico Pascual Guerrero",
  "ciudad": "Cali",
  "nombre_cliente": "Carlos Pérez",
  "telefono_cliente": "3001234567",
  "email_cliente": "carlos@ejemplo.com",
  "fecha_reserva": "2026-12-05T19:00:00-05:00",
  "duracion": 1,
  "total_precio": 85000.0,
  "estado": "confirmada",
  "motivo_cancelacion": null,
  "pago": {
    "id": 99,
    "estado_pago": "Pagado",
    "metodo_pago": "Nequi",
    "codigo_transaccion": "TXN-20261205-XYZ123",
    "fecha_pago": "2026-12-05T10:15:00-05:00",
    "monto": 85000.0
  }
}
```
> Nota sobre mayúsculas: `pago.estado_pago` devuelve `"Pendiente"`, `"Pagado"` o `"Reembolsado"` (primera letra mayúscula), mientras `reserva.estado` devuelve `"pendiente"`, `"confirmada"`, `"cancelada"` o `"finalizada"` (en minúscula).

### 3.3 Exclusivos de Administrador (`auth:sanctum` + `role:Administrador`, prefijo `/api/admin`)

| Método | Ruta | Request (body) | Respuesta principal |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/admin/centros-deportivos` | `nombre`, `direccion` (unique), `telefono`, `numero_canchas` (min 1), `municipio_id` (exists), `descripcion` (null), `parqueadero` (`si`\|`no`), `activo` (null, bool, default `true`) | `201`: `{ message, data: centro (modelo con municipio.departamento) }` |
| `PUT` | `/api/admin/centros-deportivos/{id}` | Mismos campos con `sometimes` (unique `direccion` ignora propio `id`) | `200`: `{ message, data: centro }` |
| `POST` | `/api/admin/canchas` | `centro_deportivo_id` (exists), `nombre`, `precio` (int, min `1000`), `descripcion` (null), `activo` (null, bool, default `true`) | `201`: `{ message, data: cancha (modelo con centroDeportivo.municipio) }` |
| `PUT` | `/api/admin/canchas/{id}` | Mismos campos con `sometimes` | `200`: `{ message, data: cancha }` |
| `GET` | `/api/admin/usuarios` | — | `200`: `{ data: [ { id, name, apellido, email, telefono, role, activo } ] }` |
| `PATCH` | `/api/admin/usuarios/{id}/rol` | `role` (`Usuario` \| `Administrador`) — bloquea que un admin se quite su propio rol (`422`) | `200`: `{ message, data: { id, email, role } }` |
| `PATCH` | `/api/admin/pagos/{id}` | `estado_pago` (`pendiente`\|`pagado`\|`reembolsado` o capitalizados) — normaliza a capitalizado y sincroniza `facturas`; si pasa a `Pagado` genera `codigo_transaccion` y `fecha_pago` | `200`: `{ message, data: { id, reserva_id, estado_pago, metodo_pago, codigo_transaccion, monto } }` |

### 3.4 Endpoints aún ausentes en `routes/api.php` (a tener en cuenta)
- `GET /api/departamentos` y `GET /api/municipios` (necesarios para el dropdown de registro, pues `POST /api/register` exige `municipio_id`).
- `POST /api/reservas/{id}/simular-pago` (solo existe en `routes/web.php`).
- `POST /api/verify-2fa/resend` (para reenviar código sin reenviar contraseña; hoy se reusa `POST /api/login`).
- `GET /api/reservas/{id}` (detalle individual) y `PATCH /api/me` / `PUT /api/password` (edición de perfil/contraseña).
- `/api/admin/dashboard`, `/api/admin/reservas`, `/api/admin/pagos`, `/api/admin/usuarios/{id}/estado`.

---

## 4. Flujo real de login, registro, OTP y token

### 4.1 Registro (`POST /api/register`)
1. Valida datos personales completos (`name`, `apellido`, `telefono`, `direccion`, `municipio_id`, `email`, `password` + `password_confirmation`; `senombre` y `seapellido` son opcionales en API, aunque obligatorios en el formulario web Blade).
2. Política de contraseña: mínimo **8 caracteres**, al menos una mayúscula, una minúscula y un número (`Password::min(8)->mixedCase()->numbers()`).
3. Asigna **siempre** el rol `Usuario` (`tipo_personas.tipo_persona = 'Usuario'`) y `activo = true`, ignorando cualquier rol que mande el cliente.
4. Responde `201` con `user`. **NO devuelve token ni envía OTP aún**; el usuario debe continuar al login.

### 4.2 Inicio de sesión + 2FA OTP (`POST /api/login` → `POST /api/verify-2fa`)
1. **Paso 1 — `POST /api/login`:**
   - Normaliza email (`strtolower(trim(...))`), busca usuario con `activo = true` y verifica password con `Hash::check`.
   - Si falla, responde `401`.
   - `AuthVerificationService::generateAndSendCode($user, 'login_2fa')`:
     - Genera un código numérico de 6 dígitos con `random_int(0, 999999)` relleno con ceros.
     - En transacción: marca como `used = true` todos los códigos previos no usados de ese usuario y tipo, e inserta uno nuevo en `verification_codes` con `expires_at = now() + 10 min` y `used = false`.
     - Envía el correo de forma **síncrona** (`Mail::to($user->email)->send(new CodigoVerificacionMail(...))`) usando el mailer configurado en el servidor (en Render, el transporte custom `gas` vía Google Apps Script HTTPS).
     - Si el envío falla, no lanza 500: registra error sanitizado en log y devuelve `mail_sent: false`.
   - Responde `200` con `{ requires_2fa: true, mail_sent, email, expires_in_minutes: 10, message }`. **No emite token todavía.**
2. **Paso 2 — `POST /api/verify-2fa`:**
   - Envía `{ email, code, device_name }` (recomendado en Android ej. `"android-app"` o modelo del dispositivo).
   - Busca el último registro `verification_codes` con `user_id`, `type = 'login_2fa'`, `code` exacto, `used = false` usando `lockForUpdate()` dentro de transacción.
   - Verifica `!used && expires_at->isFuture()` y marca `used = true` (un solo uso).
   - Emite un token personal de Sanctum: `$user->createToken($deviceName)->plainTextToken`.
   - Responde `200` con `{ message, token, token_type: "Bearer", role, user }`.
3. **Almacenamiento del token:**
   - **En servidor:** tabla `personal_access_tokens` (hash SHA-256 del token). En `config/sanctum.php`, `'expiration' => null` (no expira automáticamente hasta que se revoque).
   - **En Android:** guardar el `token` (y metadata mínima del `user`) en almacenamiento cifrado (`EncryptedSharedPreferences` / Android Keystore o DataStore cifrado), **nunca** en `SharedPreferences` en texto plano ni en logs.
   - Enviar en cada petición autenticada el header `Authorization: Bearer <token>`.
   - Si cualquier endpoint responde `401`, limpiar el token local y navegar a la pantalla de login.
4. **Cierre de sesión — `POST /api/logout`:**
   - Elimina el token actual (`currentAccessToken()->delete()`). En Android, limpiar el token local incluso si la llamada de red falla.

### 4.3 Recuperación de contraseña con OTP
1. `POST /api/forgot-password` con `{ email }` → genera y envía OTP de 6 dígitos con `type = 'password_reset'` (TTL 10 min). Devuelve `404` si el email no existe.
2. `POST /api/reset-password-code` con `{ email, code, password, password_confirmation }` → valida OTP de un solo uso y actualiza `users.password` con `Hash::make`.

### 4.4 Notas de robustez del backend (detectadas en lectura)
- **`TipoPersona.php`** no declara `$fillable`; `firstOrCreate(['tipo_persona' => ...])` funciona cuando `TipoPersonaSeeder` ya pobló `1 = Usuario` y `2 = Administrador`, pero fallaría en una BD vacía.
- En el login por API no se encontró rate limiting (`throttle`) explícito en `routes/api.php` (buena práctica en Android: deshabilitar botón mientras hay petición en vuelo y mostrar countdown antes de reenviar).

---

## 5. Tablas, campos y relaciones (migraciones y modelos)

### 5.1 Tablas de dominio

#### `tipo_personas` (`TipoPersona`)
- `id` (PK)
- `tipo_persona` (string, nullable) — seed oficial: `1 = Usuario`, `2 = Administrador`
- `timestamps`
- Nota: `User::getRoleName()` mapea `'Administrador'` y `'SuperAdmin'` → `'Administrador'`; cualquier otro valor → `'Usuario'`.

#### `departamentos` (`Departamento`)
- `id` (PK)
- `nombre` (string, nullable)
- `codigo` (string, nullable)
- `timestamps`
- Relación: `hasMany(Municipio)`

#### `municipios` (`Municipio`)
- `id` (PK)
- `codigo` (string, nullable)
- `nombre` (string, nullable)
- `departamento_id` (FK nullable → `departamentos.id`, onDelete/onUpdate `set null`)
- `timestamps`
- Relaciones: `belongsTo(Departamento)`, `hasMany(CentroDeportivo)`
- Seed de sedes iniciales (`CentroDeportivoSeeder`): `Cali` (Valle del Cauca), `Popayán` (Cauca), `Bogotá` (Cundinamarca), `Medellín` (Antioquia).

#### `users` (`User` — `HasApiTokens`)
- `id` (PK)
- `name` (string)
- `senombre` (string, nullable)
- `apellido` (string)
- `seapellido` (string, nullable)
- `telefono` (string)
- `direccion` (string)
- `email` (string, unique)
- `email_verified_at` (timestamp, nullable)
- `password` (string, hidden, cast `hashed`)
- `municipio_id` (FK nullable → `municipios.id`, onDelete/onUpdate `cascade`)
- `tipo_persona_id` (FK nullable → `tipo_personas.id`, onDelete/onUpdate `cascade`)
- `activo` (boolean, default `true`) — agregada por migración `2026_12_02_000001`
- `remember_token` (hidden)
- `timestamps`
- Relaciones: `belongsTo(TipoPersona, 'tipo_persona_id')`, `belongsTo(Municipio, 'municipio_id')`, `hasMany(Reserva)`, `hasMany(VerificationCode)`

#### `centro_deportivos` (`CentroDeportivo`)
- `id` (PK)
- `nombre` (string)
- `direccion` (string, unique)
- `telefono` (string, nullable)
- `numero_canchas` (integer)
- `imagen` (string, nullable) — nombre de archivo en `public/img/`
- `descripcion` (text, nullable)
- `parqueadero` (enum `'si' | 'no'`, nullable)
- `activo` (boolean, default `true`) — agregada por migración `2026_12_02_000001`
- `municipio_id` (FK nullable → `municipios.id`, onDelete/onUpdate `set null`)
- `horario_id` (FK nullable — *en migración apunta erróneamente a `centro_deportivos.id`*)
- `timestamps`
- Relaciones: `belongsTo(Municipio)`, `hasMany(Cancha)`, `hasMany(HorarioCentroDeportivo)`

#### `canchas` (`Cancha`)
- `id` (PK)
- `nombre` (string)
- `precio` (integer, COP por hora)
- `imagen` (string, nullable) — nombre de archivo en `public/img/`
- `descripcion` (string, nullable)
- `activo` (boolean, default `true`) — agregada por migración `2026_12_02_000001`
- `centro_deportivo_id` (FK nullable → `centro_deportivos.id`, onDelete/onUpdate `set null`)
- `timestamps`
- Relaciones: `belongsTo(CentroDeportivo)`, `hasMany(Reserva)`

#### `reservas` (`Reserva`)
- `id` (PK)
- `cancha_id` (FK → `canchas.id`, onDelete/onUpdate `cascade`)
- `user_id` (FK nullable → `users.id`, `nullOnDelete`) — migración `2026_12_02_000001`
- `nombre_cliente` (string)
- `telefono_cliente` (string)
- `email_cliente` (string)
- `fecha_reserva` (dateTime)
- `duracion` (integer, horas enteras)
- `total_precio` (decimal 8,2)
- `estado` (string 30, default `'confirmada'`: `pendiente`, `confirmada`, `cancelada`, `finalizada`) — migración `2026_12_02_000001`
- `codigo_comprobante` (string 40, nullable, unique) — migración `2026_12_02_000001`
- `motivo_cancelacion` (string 255, nullable) — migración `2026_12_02_000001`
- `timestamps`
- Relaciones: `belongsTo(Cancha)`, `belongsTo(User)`, `hasOne(Pago)`, `hasOne(Factura)`

#### `pagos` (`Pago`)
- `id` (PK)
- `reserva_id` (FK → `reservas.id`, `cascadeOnDelete`)
- `user_id` (FK nullable → `users.id`, `nullOnDelete`)
- `monto` (decimal 10,2)
- `metodo_pago` (string 50)
- `estado` (string 30, default `'Pendiente'`: `Pendiente`, `Pagado`, `Reembolsado`)
- `referencia_pago` (string 100, nullable)
- `codigo_transaccion` (string 60, nullable, unique)
- `fecha_pago` (timestamp, nullable)
- `timestamps`
- Índice: `['estado', 'fecha_pago']`
- Relaciones: `belongsTo(Reserva)`, `belongsTo(User)`

#### `facturas` (`Factura`)
- `id` (PK)
- `precio` (string, nullable)
- `estadodepago` (string, nullable — columna heredada)
- `metodo de pago` (string, nullable — columna heredada con espacios)
- `estado_pago` (string 30, default `'pendiente'`) — migración `2026_12_02_000001`
- `metodo_pago` (string 50, default `'efectivo'`) — migración `2026_12_02_000001`
- `reserva_id` (FK nullable → `reservas.id`, onDelete/onUpdate `set null`)
- `timestamps`
- Relación: `belongsTo(Reserva)`

#### `horario_centro_deportivos` (`HorarioCentroDeportivo`)
- `id` (PK), `horarioapertura` (time, nullable), `horariocierre` (time, nullable), `timestamps`.
- Nota: sin FK hacia `centro_deportivos`; el horario operativo real se controla por código (`06:00`–`22:00`).

#### `verification_codes` (`VerificationCode`)
- `id` (PK)
- `user_id` (FK → `users.id`, `cascadeOnDelete`)
- `code` (string 6)
- `type` (enum `'login_2fa' | 'password_reset'`)
- `expires_at` (timestamp)
- `used` (boolean, default `false`)
- `timestamps`
- Índice: `['user_id', 'type', 'used']`
- Relación: `belongsTo(User)`

### 5.2 Tablas de infraestructura Laravel
- `personal_access_tokens` (Sanctum: `tokenable_type`, `tokenable_id`, `name`, `token` SHA-256 unique, `abilities`, `last_used_at`, `expires_at`).
- `sessions`, `cache`, `jobs` (infraestructura estándar Laravel).

### 5.3 Diagrama de relaciones
```text
departamentos 1 ─── * municipios 1 ─── * centro_deportivos 1 ─── * canchas 1 ─── * reservas
                          │                                                          │  │
                          └── 1..* users * ─── 1 tipo_personas                       │  ├── 1 pagos
                                     │   │                                           │  └── 1 facturas
                                     │   └── 1..* verification_codes                 │
                                     └───────────────────────────────────────────────┘
```

---

## 6. Configuración fácil de URL base (Local ↔ Render)

### 6.1 Valores típicos según entorno
| Entorno | `API_BASE_URL` (terminar siempre en `/`) | Notas |
| :--- | :--- | :--- |
| **Emulador Android → Laravel local** | `http://10.0.2.2:8000/api/` | `10.0.2.2` apunta al `127.0.0.1` del PC host. |
| **Celular físico → Laravel local (misma Wi-Fi)** | `http://<IP_LAN_DEL_PC>:8000/api/` | Ejecutar `php artisan serve --host=0.0.0.0 --port=8000`. |
| **Producción (Render)** | `https://<tu-servicio>.onrender.com/api/` | **HTTPS obligatorio**. *(URL exacta no está en el repo; confirmar antes de release).* |

### 6.2 Estrategia recomendada en Gradle (sin hardcodear en Kotlin)
El proyecto Android (`AGP 9.5.3`, `Kotlin 2.2.10`, `minSdk 24`, `targetSdk/compileSdk 37`, Compose BOM `2026.02.01`) aún no tiene activado `buildConfig` ni permiso `INTERNET`.

Cuando se empiece a configurar Gradle:
1. Activar `buildFeatures { buildConfig = true }` en `app/build.gradle.kts`.
2. Guardar la URL en `local.properties` (ignorado por Git) o pasarla por propiedad Gradle `-PAPI_BASE_URL=...`:
   ```properties
   # local.properties (no subir a Git)
   ONCLICK_API_URL_LOCAL=http://10.0.2.2:8000/api/
   ONCLICK_API_URL_PROD=https://<tu-servicio>.onrender.com/api/
   ```
3. Exponerla mediante `buildTypes` (o `productFlavors`: `local` / `prod`) con `buildConfigField`:
   - `debug` → lee `ONCLICK_API_URL_LOCAL` (fallback `http://10.0.2.2:8000/api/`).
   - `release` → lee `ONCLICK_API_URL_PROD`.
   - Así cambiar entre local y Render en Android Studio solo requiere elegir el *Build Variant* (`localDebug` / `prodDebug` / `prodRelease`) o editar una línea en `local.properties`.
4. En el cliente Retrofit / Ktor, consumir únicamente `BuildConfig.API_BASE_URL`.
5. **Tráfico HTTP en local (seguridad):**
   - Agregar `<uses-permission android:name="android.permission.INTERNET" />` en `AndroidManifest.xml`.
   - Usar `src/debug/res/xml/network_security_config.xml` permitiendo cleartext **solo** para `10.0.2.2` y la IP LAN de pruebas (sin afectar `release`, que debe permanecer estrictamente en HTTPS contra Render).
6. **Timeouts:** en `Render` (plan gratuito con *cold start*) y en el envío síncrono de OTP vía Google Apps Script (`GasTransport` tiene timeout de 30s), configurar OkHttp con:
   - `connectTimeout`: `20–30s`
   - `readTimeout`: `35–45s` (especialmente en `POST /api/login` y `POST /api/forgot-password` para no cortar antes de que GAS responda).
   - Reusar `GET /api/health` para comprobar si el servidor está despierto antes o al mostrar errores de conexión.
