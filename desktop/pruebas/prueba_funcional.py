"""Pruebas funcionales de Onclick Escritorio: manejan la interfaz real contra un backend LOCAL.

Uso:  python prueba_funcional.py <cliente|administrador|recuperacion|pantallas>

Variables de entorno:
  ONCLICK_API_URL   API local, por ejemplo http://127.0.0.1:8000/api (se rechaza cualquier otro servidor)
  ONCLICK_DB        base SQLite del backend local, de donde se lee el código de verificación
  ONCLICK_CLAVE     contraseña de las cuentas ficticias admin.demo@example.com y cliente.demo@example.com
  ONCLICK_CAPTURAS  (opcional) carpeta donde guardar capturas; requiere ImageMagick
"""
import datetime
import os
import sqlite3
import subprocess
import sys
import time
import traceback
from pathlib import Path

AQUI = Path(__file__).resolve().parent
sys.path.insert(0, os.environ.get("ONCLICK_CODIGO", str(AQUI.parent / "codigo-fuente")))
if not os.environ.get("ONCLICK_API_URL", "").startswith(("http://127.0.0.1", "http://localhost")):
    sys.exit("Estas pruebas crean y borran datos: define ONCLICK_API_URL con un backend local.")

import customtkinter as ctk  # noqa: E402

from src import shell  # noqa: E402

CLAVE = os.environ["ONCLICK_CLAVE"]
CAPTURAS = os.environ.get("ONCLICK_CAPTURAS")
resultados: list[bool] = []
fallos: list = []


def verificar(nombre, condicion):
    resultados.append(bool(condicion))
    print("OK   " if condicion else "FALLA", nombre)


def sql(consulta, *datos):
    conexion = sqlite3.connect(os.environ["ONCLICK_DB"], timeout=9)
    try:
        return conexion.execute(consulta, datos).fetchall()
    finally:
        conexion.close()


def codigo(correo):
    return sql("SELECT code FROM verification_codes WHERE user_id = (SELECT id FROM users WHERE email = ?) AND used = 0 "
               "ORDER BY id DESC LIMIT 1", correo)[0][0]


def hijos(widget):
    for hijo in widget.winfo_children():
        yield hijo
        yield from hijos(hijo)


def boton(widget, texto):
    return next(b for b in hijos(widget) if isinstance(b, ctk.CTkButton) and str(b.cget("text")).strip().startswith(texto)
                and b.cget("state") != "disabled")


def textos(widget):
    return " ".join(str(x.cget("text")) for x in hijos(widget) if isinstance(x, ctk.CTkLabel))


def escribir(campo, valor):
    campo.entrada.delete(0, "end")
    campo.entrada.insert(0, valor)


def dialogo():
    abiertos = [x for x in hijos(app) if isinstance(x, ctk.CTkToplevel)]
    return abiertos[-1] if abiertos else None


def notificacion():
    return " ".join(textos(x) for x in app.winfo_children() if getattr(x, "es_notificacion", False))


def cortados(widget):
    """Textos y botones visibles que no caben en el espacio que recibieron."""
    lista = []
    for x in hijos(widget):
        interno = getattr(x, "_label", None) if isinstance(x, ctk.CTkLabel) else getattr(x, "_text_label", None)
        if interno is not None and x.winfo_viewable() and x.cget("text") and interno.winfo_reqwidth() > x.winfo_width() + 3:
            lista.append(x.cget("text"))
    return lista


def captura(nombre):
    if CAPTURAS:
        app.update_idletasks()
        zona = f"{app.winfo_width()}x{app.winfo_height()}+{app.winfo_rootx()}+{app.winfo_rooty()}"
        subprocess.run(["import", "-window", "root", "-crop", zona, "+repage", f"{CAPTURAS}/{nombre}.png"], check=False)


def esperar(condicion, segundos=12):
    limite = time.time() + segundos
    while time.time() < limite:
        if condicion():
            return
        yield 50
    raise TimeoutError("la pantalla no llegó al estado esperado")


def ingresar(correo):
    vista = app.vista
    escribir(vista.correo, correo)
    escribir(vista.clave, CLAVE)
    vista._entrar()
    yield from esperar(lambda: hasattr(vista, "codigo"))
    correcto = codigo(correo)
    vista.codigo.insert(0, "000000" if correcto != "000000" else "111111")
    vista._verificar()
    yield from esperar(lambda: vista.btn.cget("state") != "disabled")
    verificar("Código de verificación errado: se rechaza", app.vista is vista and "incorrecto" in textos(vista.aviso))
    vista.codigo.delete(0, "end")
    vista.codigo.insert(0, correcto)
    vista._verificar()
    yield from esperar(lambda: isinstance(app.vista, shell.Marco))
    verificar("Código correcto: entra a la aplicación", True)


def abrir(clave):
    marco = app.vista
    marco.ir(clave)
    pagina = marco.paginas[clave]
    yield from esperar(lambda: clave == "perfil" or getattr(pagina, "datos", None) is not None
                       or getattr(pagina, "catalogo", None) is not None)
    yield 400
    return pagina


def caso_administrador():
    yield from ingresar("admin.demo@example.com")
    marco = app.vista
    verificar("El administrador ve el panel", marco.es_admin and "dashboard" in marco.botones)
    p = yield from abrir("sedes")
    total = len(p.datos)
    boton(p, "Nueva").invoke()
    yield 700
    d = dialogo()
    boton(d, "Guardar").invoke()
    yield 200
    verificar("Sede sin datos: avisa y no guarda", "Completa" in textos(d))
    for campo, valor in ((d.nombre, "Sede Prueba"), (d.direccion, "Calle 1 # 2-3"), (d.telefono, "3000000000"), (d.numero, "2")):
        escribir(campo, valor)
    yield from esperar(lambda: d.municipio.opciones)
    d.municipio._elegir(*d.municipio.opciones[0])
    boton(d, "Guardar").invoke()
    yield from esperar(lambda: len(p.datos) == total + 1)
    sede = next(x for x in p.datos if x["nombre"] == "Sede Prueba")
    verificar("Sede creada", sede["activo"])
    p.formulario(p, sede)
    yield 700
    d = dialogo()
    yield from esperar(lambda: d.municipio.elegido)
    verificar("Editar sede: trae los datos guardados", d.nombre.valor() == "Sede Prueba")
    escribir(d.nombre, "Sede Prueba Dos")
    boton(d, "Guardar").invoke()
    yield from esperar(lambda: any(x["nombre"] == "Sede Prueba Dos" for x in p.datos))
    verificar("Sede editada", True)
    p._estado(sede)
    yield 500
    boton(dialogo(), "Desactivar").invoke()
    yield from esperar(lambda: any(x["id"] == sede["id"] and not x["activo"] for x in p.datos))
    verificar("Sede desactivada", True)
    p._eliminar(sede)
    yield 500
    boton(dialogo(), "Eliminar").invoke()
    yield from esperar(lambda: len(p.datos) == total)
    verificar("Sede eliminada", True)

    p = yield from abrir("canchas")
    total = len(p.datos)
    boton(p, "Nueva").invoke()
    yield 500
    d = dialogo()
    yield from esperar(lambda: d.sede.opciones)
    d.sede._elegir(*d.sede.opciones[0])
    escribir(d.nombre, "Cancha Prueba")
    escribir(d.precio, "500")
    boton(d, "Guardar").invoke()
    yield 200
    verificar("Precio menor a $ 1.000: se rechaza", "1.000" in textos(d))
    escribir(d.precio, "90.000")
    boton(d, "Guardar").invoke()
    yield from esperar(lambda: len(p.datos) == total + 1)
    cancha = next(x for x in p.datos if x["nombre"] == "Cancha Prueba")
    verificar("Cancha creada con el precio correcto", cancha["precio"] == 90000)
    p._eliminar(cancha)
    yield 500
    boton(dialogo(), "Eliminar").invoke()
    yield from esperar(lambda: len(p.datos) == total)
    verificar("Cancha eliminada", True)
    escribir(p.texto, "bogota")
    p.reiniciar()
    verificar("La búsqueda ignora tildes", p.visibles() and all(x["ciudad"] == "Bogotá" for x in p.visibles()))

    api, dia = marco.api, datetime.date.today() + datetime.timedelta(days=40)
    while not (bloques := api.disponibilidad(1, dia.isoformat(), 1)["available_slots"]):
        dia += datetime.timedelta(days=1)
    hora = bloques[0] if isinstance(bloques[0], str) else bloques[0]["hora_inicio"]
    api.reservar({"cancha_id": 1, "fecha": dia.isoformat(), "hora_inicio": hora[:5], "duracion": 1, "metodo_pago": "Efectivo"})
    p = yield from abrir("pagos")

    def pagos(estado):
        return sum(x["pago"]["estado_pago"] == estado for x in p.datos)
    antes = pagos("Pagado")
    boton(p, "Marcar pagado").invoke()
    yield 500
    boton(dialogo(), "Confirmar").invoke()
    yield from esperar(lambda: pagos("Pagado") == antes + 1)
    verificar("Pago pendiente marcado como pagado", True)
    antes = pagos("Reembolsado")
    boton(p, "Reembolsar").invoke()
    yield 500
    boton(dialogo(), "Confirmar").invoke()
    yield from esperar(lambda: pagos("Reembolsado") == antes + 1)
    verificar("Pago reembolsado", True)

    p = yield from abrir("usuarios")
    usuario = next(x for x in p.datos if x["email"] == "laura.demo@example.com")
    nuevo = "Usuario" if usuario["role"] == "Administrador" else "Administrador"
    p._cambiar(usuario, nuevo)
    yield 500
    boton(dialogo(), "Cambiar rol").invoke()
    yield from esperar(lambda: any(x["id"] == usuario["id"] and x["role"] == nuevo for x in p.datos))
    verificar("Rol de usuario actualizado", True)
    stats = marco.api.stats()["kpis"]
    p = yield from abrir("dashboard")
    verificar("El panel muestra las reservas confirmadas del mes",
              f"{stats['reservas_mes_desglose']['confirmadas']} conf." in textos(p) and stats["reservas_mes_actual"] > 0)


def caso_cliente():
    vista = app.vista
    escribir(vista.correo, "x")
    vista._entrar()
    yield 100
    verificar("Correo inválido: avisa sin llamar al servidor", vista.aviso)
    yield from ingresar("cliente.demo@example.com")
    marco = app.vista
    verificar("El cliente no ve el panel administrativo", not marco.es_admin and "usuarios" not in marco.botones)
    p = yield from abrir("inicio")
    boton(p, "Cali").invoke()
    yield 300
    verificar("Filtro por ciudad", "Bogotá" not in textos(p.zona))
    boton(p, "Reservar").invoke()
    r = marco.paginas["reservar"]
    yield from esperar(lambda: getattr(r, "bloques", None))
    dia = datetime.date.today() + datetime.timedelta(days=20)
    while len(marco.api.disponibilidad(r.cancha["id"], dia.isoformat(), 1)["available_slots"]) < 4:
        dia += datetime.timedelta(days=1)
    r.calendario._elegir(dia)
    yield 100
    yield from esperar(lambda: r.bloques and all(b.winfo_exists() for b in r.bloques.values()))
    yield 300
    primera, segunda = list(r.bloques)[:2]
    r._hora(primera)
    r._metodo("Nequi")
    boton(r, "Confirmar").invoke()
    yield from esperar(dialogo)
    yield 500
    verificar("Reserva creada con comprobante", "ONC-" in textos(dialogo()) and "Pagado" in textos(dialogo()))
    captura("reserva-confirmada")
    dialogo().destroy()
    yield from esperar(lambda: segunda in r.bloques and r.bloques[segunda].winfo_exists())
    yield 300
    verificar("El horario reservado deja de estar libre", primera not in r.bloques)
    r._hora(segunda)
    # Otra persona toma el mismo horario justo antes de confirmar.
    marco.api.reservar({"cancha_id": r.cancha["id"], "fecha": dia.isoformat(), "hora_inicio": segunda, "duracion": 1,
                        "metodo_pago": "Efectivo"})
    boton(r, "Confirmar").invoke()
    yield from esperar(notificacion)
    verificar("Horario ocupado por otra persona: avisa y no duplica", "ocupado" in notificacion() and dialogo() is None)
    yield 800
    p = yield from abrir("reservas")
    boton(p, "Cancelar").invoke()
    yield 600
    d = dialogo()
    boton(d, "Cancelar reserva").invoke()
    yield 150
    verificar("Cancelar exige un motivo", "5 caracteres" in textos(d))
    antes = sum(x["estado"] == "cancelada" for x in p.datos)
    escribir(d.motivo, "Cambio de planes")
    boton(d, "Cancelar reserva").invoke()
    yield from esperar(lambda: sum(x["estado"] == "cancelada" for x in p.datos) == antes + 1)
    verificar("Reserva cancelada", True)
    marco.api._token = "invalido"
    marco.ir("reservas")
    yield from esperar(lambda: not isinstance(app.vista, shell.Marco))
    verificar("Sesión vencida: vuelve al ingreso con un aviso", "sesión terminó" in textos(app.vista.aviso))


def caso_recuperacion():
    boton(app.vista, "Crear cuenta").invoke()
    yield 800
    d = dialogo()
    boton(d, "Crear cuenta").invoke()
    yield 150
    verificar("Registro vacío: avisa", "Completa" in textos(d))
    correo = f"nuevo{int(time.time())}@example.com"
    for clave, valor in {"name": "Ana", "apellido": "Prueba", "telefono": "3000000002", "direccion": "Calle 9",
                         "email": correo, "password": CLAVE, "password_confirmation": CLAVE + "x"}.items():
        escribir(d.campos[clave], valor)
    yield from esperar(lambda: d.municipio.opciones)
    escribir(d.municipio, "popayan")
    d.municipio.entrada._entry.focus_force()
    app.update()
    d.municipio.entrada._entry.event_generate("<KeyRelease>", keysym="n")
    yield 300
    boton(d.municipio, "Popayán").invoke()
    verificar("Buscador de municipios sin tildes", d.municipio.elegido)
    boton(d, "Crear cuenta").invoke()
    yield 150
    verificar("Contraseñas distintas: avisa", "no coinciden" in textos(d))
    escribir(d.campos["password_confirmation"], CLAVE)
    boton(d, "Crear cuenta").invoke()
    yield from esperar(lambda: not d.winfo_exists())
    verificar("Cuenta creada", sql("SELECT id FROM users WHERE email = ?", correo))
    app.vista._recuperar()
    yield 600
    d = dialogo()
    escribir(d.correo, correo)
    boton(d, "Enviar código").invoke()
    yield from esperar(lambda: hasattr(d, "codigo"))
    escribir(d.codigo, codigo(correo))
    escribir(d.clave, CLAVE + "9")
    escribir(d.confirmacion, CLAVE + "9")
    boton(d, "Actualizar").invoke()
    yield from esperar(lambda: not d.winfo_exists())
    verificar("Contraseña restablecida con el código del correo", True)


def caso_pantallas():
    yield from ingresar("admin.demo@example.com")
    marco = app.vista
    for ancho in (460, 900, 1240, 1600):
        app.geometry(f"{ancho}x780")
        yield 600
        malos = []
        for clave, *_ in marco.menu:
            p = yield from abrir(clave)
            malos += cortados(p)
            captura(f"{ancho}-{clave}")
        marco.ir("reservar", cancha=marco.paginas["inicio"].catalogo[1][0])
        yield 700
        malos += cortados(marco)
        verificar(f"Ventana de {ancho} px: 9 pantallas sin textos cortados {malos or ''}", not malos)
        verificar(f"Ventana de {ancho} px: menú {'compacto' if ancho < 940 else 'completo'}", marco.compacto == (ancho < 940))


def avanzar():
    try:
        pausa = next(guion)
    except StopIteration:
        app.destroy()
        return
    except Exception as exc:
        fallos.append(exc)
        traceback.print_exc()
        captura("fallo")
        app.destroy()
        return
    app.after(pausa, avanzar)


if __name__ == "__main__":
    caso = sys.argv[1]
    app = shell.Aplicacion()
    app.report_callback_exception = lambda *e: (fallos.append(e), traceback.print_exception(*e))
    app.geometry("1000x720+0+0")
    guion = globals()[f"caso_{caso}"]()
    app.after(700, avanzar)
    app.mainloop()
    print(f"{caso}: {sum(resultados)} de {len(resultados)} verificaciones; {len(fallos)} errores")
    sys.exit(0 if all(resultados) and not fallos else 1)
