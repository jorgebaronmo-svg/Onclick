# Guía rápida: configurar URL de la API (Local ↔ Celular ↔ Render)

`app/build.gradle.kts` lee opcionalmente dos claves desde `local.properties` (archivo ignorado por Git). Si no están definidas, usa los valores por defecto.

## 1. Emulador Android → Laravel local (por defecto)
Levanta Laravel en tu PC:
```powershell
php artisan serve --port=8000
```
No necesitas agregar nada a `local.properties`: por defecto `debug` apunta a `http://10.0.2.2:8000/api/`.

## 2. Celular físico en la misma red Wi-Fi → Laravel local
1. Levanta Laravel escuchando en todas las interfaces:
   ```powershell
   php artisan serve --host=0.0.0.0 --port=8000
   ```
2. Consulta la IPv4 de tu PC (`ipconfig`).
3. Agrega en `local.properties` (en la raíz de este proyecto Android):
   ```properties
   api.base.url.debug=http://TU_IP_LOCAL:8000/api/
   ```
4. Haz **Sync Now** en Android Studio y recompila.

> La configuración de tráfico HTTP (`network_security_config.xml`) vive únicamente en `app/src/debug/`. En `release` siempre se exige **HTTPS**.

## 3. Producción en Render (APK final)
Agrega en `local.properties`:
```properties
api.base.url.release=https://TU-SERVICIO.onrender.com/api/
```
(Y si quieres probar Render desde `debug`, pon temporalmente esa misma URL en `api.base.url.debug`.)

Luego genera la APK final (o usa el Build Variant `release` en Android Studio):
```powershell
.\gradlew.bat assembleRelease
```

## 4. Diagnóstico integrado (solo Debug)
En la pestaña **Perfil** existe la tarjeta **Diagnóstico local (Debug)** con la URL base activa y un botón **Probar conexión con API** que consulta `GET /api/health` y muestra código HTTP, latencia en ms y estado del servidor.
