# Onclick — Aplicación de Escritorio (Desktop)

> **Estado:** Pendiente de integración  
> Esta carpeta está preparada (*plug-and-play*) para recibir el código fuente del cliente de escritorio desarrollado por el integrante encargado del módulo Desktop.

## Requisitos de integración

- Debe conectarse a la **misma API REST JSON** de Onclick en producción (`https://onclick-0ffw.onrender.com/api/`) o al servidor local (`http://127.0.0.1:8000/api/`), compartiendo la base de datos **Aiven MySQL**.
- **Prohibido** subir credenciales reales (`.env`, contraseñas, tokens, `GAS_MAIL_SECRET`, `DB_PASSWORD`) ni binarios compilados (`.exe`, `.jar`).
- Debe incluir un archivo **`.env.example`** únicamente con nombres de variables y valores de ejemplo vacíos o ficticios.

## Estructura esperada

### Opción Python
```text
desktop/
├── src/                    # Código fuente de la interfaz y servicios API
├── assets/                 # Íconos y recursos gráficos
├── requirements.txt        # Dependencias Python
├── .env.example            # Plantilla de configuración sin secretos
├── .gitignore              # Ya configurado
└── README.md               # Cómo ejecutar y compilar el .exe (ej. PyInstaller)
```

### Opción Java
```text
desktop/
├── src/main/java/          # Código fuente Java
├── src/main/resources/     # Recursos gráficos / estilos
├── pom.xml (o build.gradle)# Dependencias Maven/Gradle
├── .env.example            # Plantilla de configuración sin secretos
├── .gitignore              # Ya configurado
└── README.md               # Cómo ejecutar y compilar el .jar
```

## Cómo compilar y publicar el ejecutable

- **No** subas el `.exe` ni el `.jar` al repositorio Git (ya están excluidos en `desktop/.gitignore` y `.dockerignore`).
- Publica el binario compilado en **GitHub Releases** junto con la APK de Android y actualiza la tabla en `descargas/README.md`.

## Cómo subir este módulo (sin dañar Render ni Laravel)

1. Actualiza tu repositorio local y crea tu propia rama (nunca hagas push directo a `main`):
   ```bash
   git checkout main
   git pull origin main
   git checkout -b feat/desktop-app
   ```
2. Copia **únicamente** los archivos de tu app dentro de la carpeta `desktop/`.
3. **No modifiques** `app/`, `config/`, `database/`, `resources/`, `routes/`, `Dockerfile`, `.dockerignore` ni `composer.json`.
4. Verifica con `git status` que no se cuele `.env`, `venv/`, `target/`, `dist/`, `*.exe` ni `*.jar`.
5. Haz commit, push y abre un **Pull Request** hacia `main`:
   ```bash
   git add desktop/
   git commit -m "feat(desktop): agregar aplicación de escritorio Onclick"
   git push -u origin feat/desktop-app
   ```
