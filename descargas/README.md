# Descargas — Onclick (Multiplataforma)

Los instaladores compilados se publican en **GitHub Releases** (fuera del árbol de código de Git y excluidos de la imagen de Render mediante `.dockerignore`).

| Plataforma | Archivo | Tamaño | Estado / Descarga |
|---|---|---|---|
| **Página Web (Online)** | Aplicación Laravel + Blade en Render | — | [https://onclick-0ffw.onrender.com](https://onclick-0ffw.onrender.com) |
| **Android (Móvil)** | `app-release.apk` (firmada v2, HTTPS) | 13,33 MB | [Descargar en GitHub Releases `v1.0.0`](https://github.com/jorgebaronmo-svg/Onclick/releases/tag/v1.0.0) |
| **Windows (Escritorio)** | `Onclick-Setup.exe` (asistente NSIS, HTTPS) | 16,26 MB | [GitHub Releases](https://github.com/jorgebaronmo-svg/Onclick/releases) *(subir junto a `v1.0.0` o en `v1.1.0`)* |

## Cómo verificar o ejecutar

- **Android:** instala `app-release.apk` en un teléfono Android; se conecta directamente por HTTPS a `https://onclick-0ffw.onrender.com/api/`.
- **Escritorio (Windows):** ejecuta `Onclick-Setup.exe` y sigue el asistente (*Siguiente → Siguiente → Instalar → Finalizar*). No requiere archivo `.env` ni credenciales de base de datos; se conecta por HTTPS a la misma API REST de Render.
- **Código fuente:**
  - Web (Laravel): raíz del repositorio (`app/`, `routes/`, `resources/`, `public/`).
  - Móvil (Kotlin/Compose): carpeta [`mobile/`](../mobile/).
  - Escritorio (Python/CustomTkinter): carpeta [`desktop/`](../desktop/).
  - Documentación e IEEE: carpeta [`docs/`](../docs/).
