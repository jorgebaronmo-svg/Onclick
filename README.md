# Onclick — Sistema de Reservas de Canchas Sintéticas

Proyecto académico multiplataforma desarrollado para la asignatura **Calidad del Software** (Universidad — Tema 7), grupo **`DIS32/56682/26V06/B1/VP15G/VG002`** *(cierre: domingo 3 de enero de 2027)*.

---

## Integrantes y Roles

| Integrante | Rol / Responsabilidad | Usuario GitHub |
|---|---|---|
| **Jorge Luis Barón Moreno** | Desarrollador Frontend / UI/UX, Integración Web/API, Despliegue Render/Aiven y App Android (`mobile/`) | `@jorgebaronmo-svg` |
| **Yesid Arroyo Sanchez** | Líder Técnico y Desarrollador Backend | `@ayesid` |
| **Kevin Albeiro Díaz Altamar** | Analista Funcional y Documentador Técnico | `@kevindiaz15` |

---

## Guía rápida para el docente

- **Documento final (PDF):** https://github.com/jorgebaronmo-svg/Onclick/blob/main/docs/ieee/Proyecto-Onclick-IEEE.pdf
- **Video de sustentación:** `[COMPLETAR: enlace al video]`

### 1. Ver y usar el sistema

| Entregable | Qué encontrará |
|---|---|
| [Sitio web](https://onclick-0ffw.onrender.com) | Página en producción; la primera carga puede tardar cerca de un minuto |
| [Instalador de Windows](https://github.com/jorgebaronmo-svg/Onclick/releases/download/v1.0.0/Onclick-Setup.exe) | Descarga directa del .exe |
| [APK de Android](https://github.com/jorgebaronmo-svg/Onclick/releases/download/v1.0.0/app-release.apk) | Descarga directa del .apk |
| [Release v1.0.0](https://github.com/jorgebaronmo-svg/Onclick/releases/tag/v1.0.0) | Página con ambos instaladores |

### 2. Código fuente

| Entregable | Qué encontrará |
|---|---|
| [Web y API](https://github.com/jorgebaronmo-svg/Onclick) | Laravel, en la raíz del repositorio |
| [Aplicación móvil](https://github.com/jorgebaronmo-svg/Onclick/tree/main/mobile) | Kotlin y Jetpack Compose |
| [Aplicación de escritorio](https://github.com/jorgebaronmo-svg/Onclick/tree/main/desktop) | Python y CustomTkinter |
| [README](https://github.com/jorgebaronmo-svg/Onclick/blob/main/README.md) | Instrucciones de instalación y ejecución |

### 3. Documentación y evidencias

| Entregable | Qué encontrará |
|---|---|
| [Toda la documentación](https://github.com/jorgebaronmo-svg/Onclick/tree/main/docs) | Carpeta completa, con índice |
| [Diagramas UML](https://github.com/jorgebaronmo-svg/Onclick/tree/main/docs/uml) | Casos de uso, clases, secuencia y despliegue |
| [Base de datos](https://github.com/jorgebaronmo-svg/Onclick/tree/main/docs/base-de-datos) | Diagrama, diccionario y esquema |
| [Pruebas](https://github.com/jorgebaronmo-svg/Onclick/tree/main/docs/pruebas) | Plan, informe y capturas |
| [Calidad y métricas](https://github.com/jorgebaronmo-svg/Onclick/tree/main/docs/calidad) | Normas ISO y reportes de SonarQube |
| [SonarQube Cloud](https://sonarcloud.io/project/overview?id=jorgebaronmo-svg_Onclick) | Tablero público de calidad |

### 4. Trabajo en equipo

| Entregable | Qué encontrará |
|---|---|
| [Commits](https://github.com/jorgebaronmo-svg/Onclick/commits/main) | Historial de aportes |
| [Pull requests](https://github.com/jorgebaronmo-svg/Onclick/pulls?q=is%3Apr+is%3Amerged) | Cambios integrados |
| [Primera versión del escritorio](https://github.com/kevindiaz15/app-de-escritorio) | Antecedente de Kevin Díaz; no es la versión final |

---

## Arquitectura Multiplataforma

Todos los clientes comparten **un único backend Laravel + API REST JSON** y la misma base de datos gestionada **Aiven MySQL (SSL obligatorio)**:

- **Web (HTML/Blade + Panel Admin):** Laravel 11 servido desde la raíz del repositorio en **Render** (Docker, PHP 8.4 + Apache).
- **Móvil (`mobile/` — Android APK):** App nativa en **Kotlin + Jetpack Compose** (`com.onclick.app`), con login 2FA por correo OTP (Google Apps Script HTTPS), reenvío con cooldown, registro opcional de segundo nombre/apellido, reservas, dashboard estadístico nativo con `Canvas` y CRUD completo de sedes/canchas para administradores.
- **Escritorio (`desktop/`):** App para Windows en **Python + CustomTkinter** conectada por HTTPS a la misma API REST, con login 2FA por correo OTP, reservas, panel administrativo con gráficos e instalador `Onclick-Setup.exe`.

---

## Estructura del Repositorio

> **Nota de despliegue:** Laravel permanece intacto en la raíz (`/`) para no alterar la configuración activa de Render ni el `Dockerfile`. Las carpetas `mobile/`, `desktop/`, `docs/` y `descargas/` están excluidas en `.dockerignore`, por lo que **no** afectan la imagen Docker de producción.

```text
Onclick/
├── app/, bootstrap/, config/, database/, public/, resources/, routes/, storage/   # Backend + Web Laravel (Render)
├── docker/, Dockerfile, .dockerignore, composer.json, package.json, vite.config.js
├── mobile/                  # Código fuente Android (Kotlin + Jetpack Compose) sin binarios ni firmas
├── desktop/                 # Código fuente de escritorio (Python + CustomTkinter) sin binarios
├── docs/
│   ├── base-de-datos/       # Diagramas ER y documentación del esquema (no migraciones vivas)
│   ├── plantilla/           # Plantilla IEEE (.docx)
│   ├── uml/                 # Diagramas UML
│   ├── calidad/             # Evidencias SonarQube / ISO 25010 / ISO 27001
│   ├── pruebas/             # Casos y reportes de pruebas (ISO 29119)
│   └── ieee/                # Artículo técnico final IEEE
└── descargas/               # Guía de descargas (binarios publicados en GitHub Releases)
```

---

## Enlaces del Proyecto

- **Aplicación Web y API en producción (Render):** https://onclick-0ffw.onrender.com
  - Health Check Web: https://onclick-0ffw.onrender.com/up
  - Health Check API: https://onclick-0ffw.onrender.com/api/health
- **Descargas (APK Android e instalador de Windows):** https://github.com/jorgebaronmo-svg/Onclick/releases/tag/v1.0.0 *(ver [descargas/README.md](descargas/README.md))*
- **Documentación del proyecto (IEEE, BD, UML, Calidad y Pruebas):** [`docs/README.md`](docs/README.md)
- **Video de sustentación:** `[COMPLETAR: enlace al video]`

---

## Instalación y Ejecución Local

### 1. Backend Laravel + Web
```bash
# Copiar plantilla de entorno (sin subir .env a Git)
cp .env.example .env

# Instalar dependencias y compilar assets
composer install
npm ci && npm run build

# Generar APP_KEY (si no está definida)
php artisan key:generate

# Configurar DB_* (Aiven MySQL con DB_SSL_MODE=REQUIRED) y MAIL_MAILER=gas (GAS_MAIL_URL, GAS_MAIL_SECRET)
# Ejecutar servidor accesible desde emulador/red local
php artisan serve --host=0.0.0.0 --port=8000
```

### 2. App Android (`mobile/`)
1. Abre la carpeta `mobile/` en **Android Studio** (o tu copia local de trabajo).
2. Crea el archivo `local.properties` (ignorado por Git) apuntando al SDK y a la API:
   ```properties
   sdk.dir=RUTA_A_TU_ANDROID_SDK
   # Debug local con adb reverse
   api.base.url.debug=http://127.0.0.1:8000/api/
   # Producción (HTTPS obligatorio en release)
   api.base.url.release=https://onclick-0ffw.onrender.com/api/
   ```
3. Si pruebas contra Laravel local en el emulador Android, ejecuta:
   ```bash
   adb reverse tcp:8000 tcp:8000
   ```
4. Compila con Gradle o desde Android Studio (`Build → Generate Signed App Bundle / APK...`).
   - Más detalles en [`mobile/API_SETUP.md`](mobile/API_SETUP.md).

### 3. App de Escritorio (`desktop/`)
Requiere Python 3 en Windows:
```bat
cd desktop
pip install -r requirements.txt
python main.py
```
Se conecta a la API de producción sin configuración. Para usar un backend local, define `ONCLICK_API_URL=http://127.0.0.1:8000/api`. Más detalles en [`desktop/README.md`](desktop/README.md).

---

## Pruebas Automatizadas (Backend)

```bash
php artisan test
# o directamente:
php vendor/bin/phpunit tests/Feature/GoogleAppsScriptOtpMailTest.php tests/Feature/OnclickParityFeaturesTest.php
```

---

## Reglas del Equipo (Git y Pull Requests)

- **Prohibido hacer `git push` directo a `main`** (Render vigila la rama desplegada y un error afecta producción).
- Trabaja siempre en una rama propia con prefijo descriptivo:
  - `feat/<modulo>` (ej. `feat/desktop-app`, `feat/reportes`)
  - `fix/<problema>`
  - `docs/<tema>`
  - `chore/<tarea>`
- Abre un **Pull Request (PR)** hacia `main`, revisa que no se incluyan `.env`, contraseñas, `*.jks`, `*.keystore`, `*.apk`, `*.exe` ni `*.jar`, y verifica el build de Render antes de hacer merge.
- No uses `git push --force`, `rebase` destructivo ni `squash` para preservar la autoría real de cada integrante.
