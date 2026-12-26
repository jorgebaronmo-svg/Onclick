# Descargas — Binarios de Onclick

Los ejecutables e instaladores de **Onclick** se publican en **GitHub Releases** (no se almacenan dentro del historial Git ni dentro de la imagen Docker de Render).

> **Releases del repositorio:** `https://github.com/jorgebaronmo-svg/Onclick/releases` *(o enlace al repositorio oficial del equipo)*

| Plataforma | Archivo | Versión | Estado | Enlace de descarga |
|---|---|---|---|---|
| **Android (Móvil)** | `app-release.apk` (~13,33 MB, firmada, HTTPS Render) | `v1.0.0` | Publicar en Release `v1.0.0` | [Release v1.0.0](https://github.com/jorgebaronmo-svg/Onclick/releases/tag/v1.0.0) |
| **Escritorio (Windows / JVM)** | `OnclickDesktop.exe` o `OnclickDesktop.jar` | — | Pendiente de integración | `[PENDIENTE]` |

## Notas de instalación

### Android (`app-release.apk`)
1. Descarga el archivo `app-release.apk` desde GitHub Releases en tu teléfono Android (7.0 o superior).
2. Ábrelo y acepta *"Instalar aplicaciones desconocidas"* si el sistema lo solicita.
3. La app se conecta directamente en línea vía HTTPS a `https://onclick-0ffw.onrender.com/api/`.
   - *Nota:* En el plan gratuito de Render, la primera petición tras inactividad puede tardar ~45 segundos mientras despierta el servicio.

### Escritorio (`.exe` / `.jar`)
- Pendiente de entrega e integración por el encargado del módulo `desktop/`.

## ¿Por qué los binarios NO van en Git?
- Mantienen el repositorio liviano y rápido al clonar.
- Evitan que Render copie archivos innecesarios al contenedor Docker (`.dockerignore` ya excluye `*.apk`, `*.exe`, `*.jar` y `descargas/`).
- Permiten versionado limpio (`v1.0.0`, `v1.1.0`, etc.) con notas de cambios en GitHub Releases.
