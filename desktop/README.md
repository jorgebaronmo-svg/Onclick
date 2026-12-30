# Onclick — Aplicación de escritorio 2.0

Aplicación para Windows en Python + CustomTkinter. Usa la misma **API REST** que la app móvil: no se conecta a la base de datos ni necesita configuración. Parte de la primera versión de **Kevin Albeiro Díaz Altamar** (https://github.com/kevindiaz15/app-de-escritorio), que se conserva en `versiones-anteriores/`.

| Ruta | Contenido |
|---|---|
| **`Onclick-Setup.exe`** | Instalador para Windows (Siguiente, Siguiente, Instalar, Terminar). |
| `codigo-fuente/` | Código de la aplicación. |
| `instalador/` | Guion NSIS con el que se generó el instalador. |
| `pruebas/` | 43 verificaciones funcionales que manejan la interfaz real contra un backend local. |
| `versiones-anteriores/` | `version-1-mysql/` (código original de Kevin, commit `227a754`) y `cliente-api/` (primer cliente Tkinter). |

## Instalar

Abre `Onclick-Setup.exe` y pulsa **Siguiente**. No pide permisos de administrador. Windows puede mostrar «Windows protegió su PC» porque el instalador no está firmado: **Más información → Ejecutar de todas formas**. Se desinstala desde *Configuración → Aplicaciones → Onclick*.

El primer ingreso puede tardar hasta 45 segundos si el servidor gratuito está suspendido.

## Qué incluye

- **Cuenta:** ingreso con código de 6 dígitos por correo, registro y recuperación de contraseña.
- **Cliente:** sedes y canchas con fotos, filtro por ciudad, reserva con calendario y horarios, comprobante, cancelación y perfil.
- **Administrador:** panel con gráficos, sedes, canchas, reservas, pagos, usuarios y roles.
- **Ventana adaptable** desde 420 px de ancho.

La API no ofrece editar el perfil, pagar después una reserva pendiente, desactivar usuarios ni subir fotos; por eso la aplicación no muestra esas opciones.

## Ejecutar desde el código

```bat
cd codigo-fuente
pip install -r requirements.txt
python main.py
```

Para usar otro servidor, define `ONCLICK_API_URL` (por ejemplo `http://127.0.0.1:8000/api`).

## Generar el instalador

```bat
cd codigo-fuente
pip install pyinstaller
pyinstaller --noconfirm --windowed --onedir --name Onclick --icon assets\onclick.ico --add-data "assets;assets" --collect-all customtkinter main.py
```

Copia el contenido de `dist\Onclick` y `onclick.ico` en `instalador\app\` y ejecuta `makensis onclick.nsi` (NSIS 3).

## Pruebas

Resultado del 29/12/2026: 43 de 43 verificaciones y 91,5 % de cobertura de líneas. Las variables necesarias están al inicio de `pruebas/prueba_funcional.py`; solo acepta un servidor local, porque crea y borra datos.
