"""Pantallas del cliente: inicio, reserva, mis reservas y perfil."""
from __future__ import annotations

import calendar
import tkinter as tk
from datetime import date, datetime, timedelta
from typing import Any, Callable

import customtkinter as ctk

from . import theme as T
from .api import ApiError
from .config import BOGOTA, DIAS, MESES, cop, fecha_hora, fecha_larga, hoy
from .images import Foto, icono
from .widgets import (Avatar, Aviso, Boton, Campo, Dato, Dialogo, Etiqueta, Fila, Filtros, Pagina, Rejilla, Tarjeta, Texto,
                      ancho_logico, estado_vacio)

METODOS = ("Efectivo", "Nequi", "Daviplata", "PSE", "Tarjeta")
LOTE = 24


def vaciar(marco: Any) -> None:
    for hijo in marco.winfo_children():
        hijo.destroy()


def pagado(reserva: dict[str, Any]) -> str:
    return (reserva.get("pago") or {}).get("estado_pago") or "Pendiente"


class Listado(Pagina):
    """Pantalla que descarga una lista, la filtra y la muestra en tarjetas."""

    minimo = 320
    vacio = ("info", "No hay registros", "")

    def construir(self) -> None:
        self.accion("Actualizar", self.refrescar, "borde", "refresh")
        self.zona_filtros = ctk.CTkFrame(self.cuerpo, fg_color="transparent")
        self.zona_filtros.grid(row=0, column=0, sticky="ew", padx=6, pady=(4, 8))
        self.zona_filtros.grid_columnconfigure(0, weight=1)
        self.zona = ctk.CTkFrame(self.cuerpo, fg_color="transparent")
        self.zona.grid(row=1, column=0, sticky="ew")
        self.zona.grid_columnconfigure(0, weight=1)
        self.datos: list[dict[str, Any]] | None = None
        self.limite = LOTE
        self.filtros()

    def filtros(self) -> None:
        """Agrega los filtros de la pantalla."""

    def buscador(self, ejemplo: str) -> Campo:
        campo = Campo(self.zona_filtros, "Buscar", ejemplo)
        campo.grid(row=0, column=0, sticky="ew", pady=(0, 10))
        self._espera: str | None = None

        def esperar(_evento: Any) -> None:
            if self._espera:
                self.after_cancel(self._espera)
            self._espera = self.after(250, self.reiniciar)
        campo.entrada.bind("<KeyRelease>", esperar, add="+")
        return campo

    def consultar(self) -> Any:
        raise NotImplementedError

    def visibles(self) -> list[dict[str, Any]]:
        return self.datos or []

    def tarjeta(self, master: Any, registro: dict[str, Any]) -> Any:
        raise NotImplementedError

    def refrescar(self) -> None:
        if self.datos is None:
            vaciar(self.zona)
            Texto(self.zona, "Cargando…", 14, color=T.MUTED, anchor="center").grid(row=0, column=0, sticky="ew", pady=60)
        self.pedir(self.consultar, self._recibir, self._fallo)

    def _recibir(self, datos: Any) -> None:
        self.datos = datos
        self.pintar()

    def _fallo(self, exc: Exception) -> None:
        if self.datos is not None:
            self.app.notificar(str(exc), "error")
            return
        vaciar(self.zona)
        estado_vacio(self.zona, "alert", "No pudimos cargar la información", str(exc), ("Reintentar", self.refrescar)
                     ).grid(row=0, column=0, sticky="ew", padx=6)

    def reiniciar(self, *_args: Any) -> None:
        self.limite = LOTE
        if self.datos is not None:
            self.pintar()

    def pintar(self) -> None:
        vaciar(self.zona)
        registros = self.visibles()
        if not registros:
            estado_vacio(self.zona, *self.vacio).grid(row=0, column=0, sticky="ew", padx=6)
            return
        rejilla = Rejilla(self.zona, self.minimo)
        rejilla.grid(row=0, column=0, sticky="ew")
        for registro in registros[:self.limite]:
            rejilla.agregar(self.tarjeta(rejilla, registro))
        if len(registros) > self.limite:
            Boton(self.zona, f"Ver más ({len(registros) - self.limite})", self._mas, "borde").grid(row=1, column=0, pady=14)

    def _mas(self) -> None:
        self.limite += LOTE
        self.pintar()


def tarjeta_sede(master: Any, sede: dict[str, Any], pie: Callable[[Any], Any] | None = None, admin: bool = False) -> Tarjeta:
    tarjeta = Tarjeta(master)
    tarjeta.grid_columnconfigure(0, weight=1)
    Foto(tarjeta, sede["imagen_url"], 150, "stadium").grid(row=0, column=0, sticky="ew", padx=8, pady=(8, 6))
    Texto(tarjeta, sede["nombre"], 15, True).grid(row=1, column=0, sticky="ew", padx=16)
    lugar = ", ".join(x for x in (sede["ciudad"], sede["departamento"]) if x) or "Colombia"
    Dato(tarjeta, "pin", f"{lugar} · {sede['direccion']}").grid(row=2, column=0, sticky="ew", padx=16, pady=(2, 0))
    Dato(tarjeta, "phone", sede["telefono"] or "Sin teléfono").grid(row=3, column=0, sticky="ew", padx=16)
    marcas = Fila(tarjeta)
    marcas.grid(row=4, column=0, sticky="ew", padx=16, pady=(6, 4))
    if admin:
        marcas.agregar(Etiqueta(marcas, "Activa" if sede["activo"] else "Inactiva"))
    marcas.agregar(Etiqueta(marcas, f"{sede['numero_canchas']} canchas", (T.PRIMARY_SOFT, T.PRIMARY)))
    if str(sede["parqueadero"]).lower() == "si":
        marcas.agregar(Etiqueta(marcas, "Parqueadero", (T.PRIMARY_SOFT, T.PRIMARY)))
    tarjeta.grid_rowconfigure(5, weight=1)
    if sede["descripcion"]:
        Texto(tarjeta, sede["descripcion"], 12, color=T.MUTED).grid(row=5, column=0, sticky="new", padx=16)
    if pie:
        pie(tarjeta).grid(row=6, column=0, sticky="ew", padx=16, pady=(8, 14))
    return tarjeta


def tarjeta_cancha(master: Any, cancha: dict[str, Any], pie: Callable[[Any], Any], admin: bool = False) -> Tarjeta:
    tarjeta = Tarjeta(master)
    tarjeta.grid_columnconfigure(0, weight=1)
    Foto(tarjeta, cancha["imagen_url"], 160, "ball").grid(row=0, column=0, sticky="ew", padx=8, pady=(8, 6))
    Texto(tarjeta, cancha["nombre"], 15, True).grid(row=1, column=0, sticky="ew", padx=16)
    Dato(tarjeta, "pin", " · ".join(x for x in (cancha["sede"], cancha["ciudad"]) if x) or "Sin sede").grid(
        row=2, column=0, sticky="ew", padx=16)
    marcas = Fila(tarjeta)
    marcas.grid(row=3, column=0, sticky="ew", padx=16, pady=(6, 4))
    marcas.agregar(Etiqueta(marcas, f"{cop(cancha['precio'])} / hora", (T.ACCENT, T.TEXT)))
    if admin:
        marcas.agregar(Etiqueta(marcas, "Activa" if cancha["activo"] else "Mantenimiento"))
    tarjeta.grid_rowconfigure(4, weight=1)
    if cancha["descripcion"]:
        Texto(tarjeta, cancha["descripcion"], 12, color=T.MUTED).grid(row=4, column=0, sticky="new", padx=16)
    pie(tarjeta).grid(row=5, column=0, sticky="ew", padx=16, pady=(8, 14))
    return tarjeta


class Inicio(Pagina):
    subtitulo = "Elige tu sede y reserva tu próxima cancha"

    def construir(self) -> None:
        self.lbl_titulo.configure(text=f"Hola, {self.app.usuario.get('name', '')}")
        self.accion("Actualizar", self.refrescar, "borde", "refresh")
        self.ciudad: str | None = None
        self.sede: int | None = None
        self.catalogo: tuple[list, list] | None = None
        self.zona = ctk.CTkFrame(self.cuerpo, fg_color="transparent")
        self.zona.grid(row=0, column=0, sticky="ew")
        self.zona.grid_columnconfigure(0, weight=1)

    def refrescar(self) -> None:
        if self.catalogo is None:
            vaciar(self.zona)
            Texto(self.zona, "Cargando sedes y canchas…", 14, color=T.MUTED, anchor="center").grid(
                row=0, column=0, sticky="ew", pady=60)
        self.pedir(lambda: (self.api.sedes(), self.api.canchas()), self._recibir, self._fallo)

    def _fallo(self, exc: Exception) -> None:
        if self.catalogo is not None:
            self.app.notificar(str(exc), "error")
            return
        vaciar(self.zona)
        estado_vacio(self.zona, "alert", "No pudimos cargar las canchas", str(exc), ("Reintentar", self.refrescar)).grid(
            row=0, column=0, sticky="ew", padx=6)

    def _recibir(self, catalogo: tuple[list, list]) -> None:
        if catalogo != self.catalogo:
            self.catalogo = catalogo
            self.pintar()

    def pintar(self) -> None:
        vaciar(self.zona)
        sedes, canchas = self.catalogo or ([], [])
        ciudades = sorted({s["ciudad"] for s in sedes if s["ciudad"]})
        filtros = Filtros(self.zona, [(None, "Todas"), *((c, c) for c in ciudades)], self._ciudad, self.ciudad)
        filtros.grid(row=0, column=0, sticky="ew", padx=6, pady=(2, 10))
        visibles = [s for s in sedes if self.ciudad in (None, s["ciudad"])]
        Texto(self.zona, f"Sedes disponibles ({len(visibles)})", 17, True).grid(row=1, column=0, sticky="ew", padx=8)
        rejilla = Rejilla(self.zona, 280)
        rejilla.grid(row=2, column=0, sticky="ew", pady=(2, 10))
        for sede in visibles:
            elegida = sede["id"] == self.sede
            tarjeta = tarjeta_sede(rejilla, sede, lambda m, s=sede, e=elegida: Boton(
                m, "Ver todas las sedes" if e else "Ver canchas", lambda: self._sede(None if e else s["id"]),
                "primario" if e else "borde", height=36))
            if elegida:
                tarjeta.configure(border_width=2, border_color=T.PRIMARY)
            rejilla.agregar(tarjeta)
        ids = {s["id"] for s in visibles}
        lista = [c for c in canchas if c["centro_deportivo_id"] in ids and self.sede in (None, c["centro_deportivo_id"])]
        nombre = next((s["nombre"] for s in sedes if s["id"] == self.sede), None)
        self.lbl_canchas = Texto(self.zona, f"Canchas sintéticas ({len(lista)})" + (f" · {nombre}" if nombre else ""), 17, True)
        self.lbl_canchas.grid(row=3, column=0, sticky="ew", padx=8)
        if not lista:
            estado_vacio(self.zona, "ball", "No hay canchas para este filtro", "Prueba con otra ciudad o muestra todas "
                         "las sedes.", ("Mostrar todas", lambda: self._ciudad(None))).grid(
                row=4, column=0, sticky="ew", padx=6, pady=8)
            return
        rejilla = Rejilla(self.zona, 280)
        rejilla.grid(row=4, column=0, sticky="ew", pady=(2, 14))
        for cancha in lista:
            rejilla.agregar(tarjeta_cancha(rejilla, cancha, lambda m, c=cancha: Boton(
                m, "Reservar", lambda: self.app.ir("reservar", cancha=c), icon="calendar", height=38)))

    def _ciudad(self, ciudad: str | None) -> None:
        self.ciudad, self.sede = ciudad, None
        self.pintar()
        self.cuerpo.arriba()

    def _sede(self, sede: int | None) -> None:
        self.sede = sede
        self.pintar()
        if sede:
            self.after(150, self._bajar)

    def _bajar(self) -> None:
        total = max(1, self.zona.winfo_height())
        self.cuerpo._parent_canvas.yview_moveto(self.lbl_canchas.winfo_y() / total)


class Calendario(ctk.CTkFrame):
    """Mes navegable; los días anteriores a hoy no se pueden elegir."""

    def __init__(self, master: Any, al_elegir: Callable[[date], None]) -> None:
        super().__init__(master, fg_color="transparent")
        self.al_elegir, self.elegido = al_elegir, hoy()
        self.mes = self.elegido.replace(day=1)
        for i in range(7):
            self.grid_columnconfigure(i, weight=1, uniform="d")
        flecha = {"width": 36, "height": 34, "corner_radius": 17, "text": "", "fg_color": T.PRIMARY_SOFT,
                  "hover_color": T.OUTLINE, "cursor": "hand2"}
        self.antes = ctk.CTkButton(self, image=icono("left"), command=lambda: self._mover(-1), **flecha)
        self.antes.grid(row=0, column=0, pady=(0, 6))
        self.nombre = ctk.CTkLabel(self, text="", font=T.font(14, True), text_color=T.TEXT)
        self.nombre.grid(row=0, column=1, columnspan=5)
        ctk.CTkButton(self, image=icono("right"), command=lambda: self._mover(1), **flecha).grid(row=0, column=6, pady=(0, 6))
        for i, dia in enumerate(DIAS):
            ctk.CTkLabel(self, text=dia, font=T.font(11, True), text_color=T.MUTED, width=20).grid(row=1, column=i)
        self.dias = []
        for i in range(42):
            boton = ctk.CTkButton(self, text="", width=30, height=34, corner_radius=10, font=T.font(12, True))
            boton.grid(row=2 + i // 7, column=i % 7, sticky="ew", padx=2, pady=2)
            self.dias.append(boton)
        self.pintar()

    def _mover(self, meses: int) -> None:
        indice = self.mes.year * 12 + self.mes.month - 1 + meses
        self.mes = date(indice // 12, indice % 12 + 1, 1)
        self.pintar()

    def fijar(self, dia: date) -> None:
        self.elegido, self.mes = dia, dia.replace(day=1)
        self.pintar()

    def _elegir(self, dia: date) -> None:
        self.elegido = dia
        self.pintar()
        self.al_elegir(dia)

    def pintar(self) -> None:
        self.nombre.configure(text=f"{MESES[self.mes.month - 1]} de {self.mes.year}")
        self.antes.configure(state="normal" if self.mes > hoy().replace(day=1) else "disabled")
        primero = self.mes.weekday()
        cantidad = calendar.monthrange(self.mes.year, self.mes.month)[1]
        for i, boton in enumerate(self.dias):
            numero = i - primero + 1
            if not 1 <= numero <= cantidad:
                boton.configure(text="", state="disabled", fg_color="transparent", border_width=0)
                continue
            dia = self.mes.replace(day=numero)
            activo, elegido = dia >= hoy(), dia == self.elegido
            boton.configure(
                text=str(numero), state="normal" if activo else "disabled", command=lambda d=dia: self._elegir(d),
                fg_color=T.PRIMARY if elegido else "transparent", hover_color=T.PRIMARY_HOVER if elegido else T.PRIMARY_SOFT,
                text_color="#FFFFFF" if elegido else T.TEXT, text_color_disabled="#B5C0BB",
                border_width=1 if dia == hoy() else 0, border_color=T.PRIMARY)


class Reservar(Pagina):
    titulo = "Reservar cancha"

    ESTADOS = {"disponible": ("Libre", T.SURFACE, T.TEXT, T.PRIMARY), "reservado": ("Ocupado", T.ERROR_SOFT, T.ERROR, T.ERROR_SOFT),
               "pasado": ("Pasado", T.NEUTRAL_SOFT, "#8A9892", T.NEUTRAL_SOFT),
               "mantenimiento": ("Mantenimiento", T.WARNING_SOFT, T.WARNING, T.WARNING_SOFT)}

    def construir(self) -> None:
        self.accion("Volver", lambda: self.app.ir("inicio"), "borde", "left")
        self.zona = ctk.CTkFrame(self.cuerpo, fg_color="transparent")
        self.zona.grid(row=0, column=0, sticky="ew")
        tk.Misc.bind(self.zona, "<Configure>", self._medir, add="+")
        self.dos: bool | None = None
        self.izq = ctk.CTkFrame(self.zona, fg_color="transparent")
        self.der = ctk.CTkFrame(self.zona, fg_color="transparent")
        for columna in (self.izq, self.der):
            columna.grid_columnconfigure(0, weight=1)
        pie = ctk.CTkFrame(self, fg_color=T.SURFACE, corner_radius=0)
        pie.grid(row=2, column=0, sticky="ew")
        pie.grid_columnconfigure(0, weight=1)
        self.lbl_total = Texto(pie, "", 12, color=T.MUTED)
        self.lbl_total.grid(row=0, column=0, sticky="ew", padx=(24, 8), pady=(10, 0))
        self.lbl_monto = Texto(pie, "", 20, True, T.PRIMARY)
        self.lbl_monto.grid(row=1, column=0, sticky="ew", padx=(24, 8), pady=(0, 10))
        self.btn = Boton(pie, "Confirmar reserva", self._confirmar, height=46, size=14)
        self.btn.grid(row=0, column=1, rowspan=2, padx=(8, 24))
        self.cancha: dict[str, Any] = {}

    def _medir(self, evento: Any) -> None:
        dos = ancho_logico(self, evento.width) >= 760
        if dos == self.dos:
            return
        self.dos = dos
        self.zona.grid_columnconfigure(0, weight=1, uniform="c")
        self.zona.grid_columnconfigure(1, weight=1 if dos else 0, uniform="c" if dos else "")
        self.izq.grid(row=0, column=0, sticky="new", padx=6)
        self.der.grid(row=0 if dos else 1, column=1 if dos else 0, sticky="new", padx=6)

    def _seccion(self, columna: Any, titulo: str) -> Tarjeta:
        tarjeta = Tarjeta(columna)
        tarjeta.grid(row=len(columna.winfo_children()), column=0, sticky="ew", pady=(0, 12))
        tarjeta.grid_columnconfigure(0, weight=1)
        Texto(tarjeta, titulo, 15, True).grid(row=0, column=0, sticky="ew", padx=16, pady=(12, 6))
        return tarjeta

    def abrir(self, cancha: dict[str, Any]) -> None:
        self.cancha, self.hora, self.duracion, self.metodo, self.fecha = cancha, None, 1, "Efectivo", hoy()
        self.lbl_titulo.configure(text=cancha["nombre"])
        self.lbl_subtitulo.configure(text=" · ".join(
            x for x in (cancha["sede"], cancha["ciudad"], f"{cop(cancha['precio'])} / hora") if x))
        vaciar(self.izq)
        vaciar(self.der)
        Foto(self.izq, cancha["imagen_url"], 190, "ball", T.BG).grid(row=0, column=0, sticky="ew", pady=(0, 12))
        caja = self._seccion(self.izq, "1. Fecha y duración")
        self.lbl_fecha = Dato(caja, "calendar", fecha_larga(self.fecha), 13, T.TEXT)
        self.lbl_fecha.grid(row=1, column=0, sticky="ew", padx=16, pady=(0, 6))
        self.calendario = Calendario(caja, self._fecha)
        self.calendario.grid(row=2, column=0, sticky="ew", padx=12)
        Texto(caja, "Duración de la reserva", 12, True).grid(row=3, column=0, sticky="ew", padx=16, pady=(10, 4))
        Filtros(caja, [(h, f"{h} h") for h in range(1, 7)], self._duracion, 1).grid(
            row=4, column=0, sticky="ew", padx=16, pady=(0, 14))
        self.caja_horas = self._seccion(self.der, "2. Horario (06:00 – 22:00)")
        self.zona_horas = ctk.CTkFrame(self.caja_horas, fg_color="transparent")
        self.zona_horas.grid(row=1, column=0, sticky="ew", padx=12, pady=(0, 12))
        self.zona_horas.grid_columnconfigure(0, weight=1)
        caja = self._seccion(self.der, "3. Método de pago")
        Filtros(caja, [(m, m) for m in METODOS], self._metodo, "Efectivo").grid(row=1, column=0, sticky="ew", padx=16)
        self.lbl_metodo = Texto(caja, "", 12, color=T.MUTED)
        self.lbl_metodo.grid(row=2, column=0, sticky="ew", padx=16, pady=8)
        self.referencia = Campo(caja, "Referencia de pago (opcional)", "Ej.: COMP-123456")
        self.referencia.grid(row=3, column=0, sticky="ew", padx=16, pady=(0, 14))
        self.cliente: dict[str, Campo] = {}
        if self.app.es_admin:
            caja = self._seccion(self.der, "4. Datos del cliente")
            Texto(caja, "Si los dejas vacíos, la reserva queda a tu nombre.", 12, color=T.MUTED).grid(
                row=1, column=0, sticky="ew", padx=16)
            for i, (clave, titulo) in enumerate((("nombre_cliente", "Nombre"), ("telefono_cliente", "Teléfono"),
                                                 ("email_cliente", "Correo electrónico"))):
                self.cliente[clave] = Campo(caja, titulo)
                self.cliente[clave].grid(row=i + 2, column=0, sticky="ew", padx=16, pady=(4, 14 if i == 2 else 0))
        self._metodo("Efectivo")
        self.cuerpo.arriba()

    def _fecha(self, dia: date) -> None:
        self.fecha = dia
        self.lbl_fecha.destroy()
        self.lbl_fecha = Dato(self.calendario.master, "calendar", fecha_larga(dia), 13, T.TEXT)
        self.lbl_fecha.grid(row=1, column=0, sticky="ew", padx=16, pady=(0, 6))
        self.refrescar()

    def _duracion(self, horas: int) -> None:
        self.duracion = horas
        self.refrescar()

    def _metodo(self, metodo: str) -> None:
        self.metodo = metodo
        efectivo = metodo == "Efectivo"
        self.lbl_metodo.configure(text="Pago en sede: la reserva quedará confirmada con el pago pendiente." if efectivo
                                  else f"Pago simulado con {metodo}: quedará aprobado al confirmar la reserva.")
        if efectivo:
            self.referencia.grid_remove()
        else:
            self.referencia.grid()

    def refrescar(self) -> None:
        self.hora = None
        self._total()
        vaciar(self.zona_horas)
        Texto(self.zona_horas, "Consultando horarios…", 13, color=T.MUTED, anchor="center").grid(
            row=0, column=0, sticky="ew", pady=40)
        consulta = (self.cancha["id"], self.fecha.isoformat(), self.duracion)

        def vigente() -> bool:  # Descarta respuestas viejas si ya se cambió de fecha
            return consulta == (self.cancha["id"], self.fecha.isoformat(), self.duracion)

        def fallo(exc: Exception) -> None:
            if vigente():
                vaciar(self.zona_horas)
                Aviso(self.zona_horas, str(exc), "error").grid(row=0, column=0, sticky="ew")
                Boton(self.zona_horas, "Reintentar", self.refrescar, "borde").grid(row=1, column=0, pady=10)
        self.pedir(lambda: self.api.disponibilidad(*consulta), lambda d: self._horas(d["bloques"]) if vigente() else None,
                   fallo)

    def _horas(self, bloques: list[dict[str, Any]]) -> None:
        vaciar(self.zona_horas)
        self.bloques: dict[str, ctk.CTkButton] = {}
        libres = 0
        rejilla = Rejilla(self.zona_horas, 104, 6, 8)
        for bloque in bloques:
            hora, estado = bloque["hora_inicio"], bloque["estado"]
            # El último bloque debe terminar a las 22:00 como máximo.
            if estado == "disponible" and int(hora[:2]) + self.duracion > 22:
                texto, fondo, color, borde = ("Cierra 22:00", T.NEUTRAL_SOFT, "#8A9892", T.NEUTRAL_SOFT)
                estado = "cierre"
            else:
                texto, fondo, color, borde = self.ESTADOS[estado]
            libre = estado == "disponible"
            libres += libre
            boton = ctk.CTkButton(
                rejilla, text=f"{hora}\n{texto}", height=52, width=60, corner_radius=12, font=T.font(12, True),
                fg_color=fondo, text_color=color, text_color_disabled=color, border_width=1, border_color=borde,
                hover_color=T.PRIMARY_SOFT, state="normal" if libre else "disabled", command=lambda h=hora: self._hora(h))
            rejilla.agregar(boton)
            if libre:
                boton.configure(cursor="hand2")
                self.bloques[hora] = boton
        if libres:
            Etiqueta(self.zona_horas, f"{libres} horarios libres", (T.SUCCESS_SOFT, T.SUCCESS)).grid(
                row=0, column=0, sticky="w", padx=4, pady=(0, 6))
        else:
            Aviso(self.zona_horas, f"No quedan horarios libres para {self.duracion} h en esta fecha. Prueba otra duración "
                  "u otro día.", "alerta").grid(row=0, column=0, sticky="ew", padx=4, pady=(0, 6))
        rejilla.grid(row=1, column=0, sticky="ew")

    def _hora(self, hora: str) -> None:
        self.hora = hora
        for clave, boton in self.bloques.items():
            activo = clave == hora
            boton.configure(text=f"{clave}\n{'Elegido' if activo else 'Libre'}", fg_color=T.PRIMARY if activo else T.SURFACE,
                            text_color="#FFFFFF" if activo else T.TEXT,
                            hover_color=T.PRIMARY_HOVER if activo else T.PRIMARY_SOFT)
        self._total()

    def _total(self) -> None:
        rango = f" · {self.hora} – {int(self.hora[:2]) + self.duracion:02d}:00" if self.hora else " · elige un horario"
        self.lbl_total.configure(text=f"Total estimado ({self.duracion} h){rango}")
        self.lbl_monto.configure(text=cop(self.cancha["precio"] * self.duracion))
        self.btn.configure(state="normal" if self.hora else "disabled",
                           fg_color=T.PRIMARY if self.hora else "#8FA59C", border_color=T.PRIMARY if self.hora else "#8FA59C",
                           text_color_disabled="#FFFFFF")

    def _confirmar(self) -> None:
        datos = {"cancha_id": self.cancha["id"], "fecha": self.fecha.isoformat(), "hora_inicio": self.hora,
                 "duracion": self.duracion, "metodo_pago": self.metodo}
        if self.metodo != "Efectivo" and self.referencia.valor():
            datos["referencia_pago"] = self.referencia.valor()
        datos.update({k: c.valor() for k, c in self.cliente.items() if c.valor()})
        self.btn.ocupado("Reservando…")

        def listo(data: dict[str, Any]) -> None:
            self.btn.ocupado(None)
            self.refrescar()
            comprobante(self, data["data"], data["message"], ("Ver mis reservas", lambda: self.app.ir("reservas")))

        def fallo(exc: Exception) -> None:
            self.btn.ocupado(None)
            self._total()
            self.app.notificar(str(exc), "error")
            if isinstance(exc, ApiError) and exc.status == 409:
                self.refrescar()
        self.pedir(lambda: self.api.reservar(datos), listo, fallo)


def comprobante(master: Any, reserva: dict[str, Any], mensaje: str = "", accion: tuple[str, Callable] | None = None) -> Dialogo:
    dialogo = Dialogo(master, "¡Reserva confirmada!" if mensaje else "Comprobante", 460, 600)
    cuerpo = dialogo.cuerpo
    cancelada = reserva["estado"] == "cancelada"
    cabecera = dialogo.poner(ctk.CTkFrame(cuerpo, fg_color="transparent"))
    cabecera.grid_columnconfigure(0, weight=1)
    ctk.CTkLabel(cabecera, text="", image=icono("close" if cancelada else "check", T.ERROR if cancelada else T.SUCCESS, 52)
                 ).grid(row=0, column=0, pady=4)
    Texto(cabecera, reserva["codigo_comprobante"] or f"Reserva #{reserva['id']}", 18, True, T.PRIMARY, "center").grid(
        row=1, column=0, sticky="ew")
    if mensaje:
        Texto(cabecera, mensaje, 13, color=T.MUTED, anchor="center").grid(row=2, column=0, sticky="ew")
    pago = reserva.get("pago") or {}
    tarjeta = dialogo.poner(Tarjeta(cuerpo))
    tarjeta.grid_columnconfigure(1, weight=1)
    filas = [("Cancha", reserva["cancha_nombre"]), ("Sede", " · ".join(x for x in (reserva["sede"], reserva["ciudad"]) if x)),
             ("Cliente", reserva["nombre_cliente"]), ("Fecha", fecha_hora(reserva["fecha_reserva"])),
             ("Duración", f"{reserva['duracion']} h"), ("Estado", reserva["estado"].capitalize()),
             ("Pago", f"{pago.get('metodo_pago', '—')} · {pagado(reserva)}"), ("Transacción", pago.get("codigo_transaccion")),
             ("Motivo", reserva["motivo_cancelacion"]), ("Total", cop(reserva["total_precio"]))]
    for i, (nombre, valor) in enumerate((n, v) for n, v in filas if v):
        total = nombre == "Total"
        ctk.CTkLabel(tarjeta, text=nombre, font=T.font(12), text_color=T.MUTED, anchor="w", width=90).grid(
            row=i, column=0, sticky="nw", padx=(16, 8), pady=(12 if i == 0 else 3, 12 if total else 3))
        Texto(tarjeta, valor, 16 if total else 13, True, T.PRIMARY if total else T.TEXT).grid(
            row=i, column=1, sticky="ew", padx=(0, 16), pady=(12 if i == 0 else 3, 12 if total else 3))
    if accion:
        def seguir() -> None:
            dialogo.destroy()
            accion[1]()
        dialogo.boton(accion[0], seguir)
    dialogo.boton("Cerrar", dialogo.destroy, "suave")
    return dialogo


class Cancelar(Dialogo):
    def __init__(self, pagina: Listado, reserva: dict[str, Any]) -> None:
        super().__init__(pagina, "Cancelar reserva", 460, 380)
        self.pagina, self.reserva = pagina, reserva
        self.poner(Texto(self.cuerpo, f"{reserva['cancha_nombre']} · {fecha_hora(reserva['fecha_reserva'])}", 14, True))
        self.poner(Texto(self.cuerpo, "El horario quedará libre para otros jugadores. Esta acción no se puede deshacer.",
                         12, color=T.MUTED), 0)
        self.motivo = self.poner(Campo(self.cuerpo, "Motivo de la cancelación *", "Mínimo 5 caracteres"))
        self.btn = self.boton("Cancelar reserva", self._enviar, "peligro")
        self.boton("Volver", self.destroy, "suave")

    def _enviar(self) -> None:
        motivo = self.motivo.valor()
        if len(motivo) < 5:
            return self.error("Escribe un motivo de al menos 5 caracteres.")
        self.btn.ocupado("Cancelando…")

        def listo(data: dict[str, Any]) -> None:
            self.destroy()
            self.pagina.app.notificar(data["message"])
            self.pagina.refrescar()

        def fallo(exc: Exception) -> None:
            self.btn.ocupado(None)
            self.error(str(exc))
        self.pagina.pedir(lambda: self.pagina.api.cancelar(self.reserva["id"], motivo[:255]), listo, fallo)


class MisReservas(Listado):
    titulo = "Mis reservas"
    subtitulo = "Consulta comprobantes y gestiona cancelaciones"
    mostrar_cliente = False

    def filtros(self) -> None:
        self.vacio = ("calendar", "No hay reservas para mostrar", "Explora las canchas disponibles y agenda tu próximo "
                      "partido.", ("Ver canchas", lambda: self.app.ir("inicio")))
        self.estado = Filtros(self.zona_filtros, [(None, "Todas"), ("confirmada", "Confirmadas"), ("pendiente", "Pendientes"),
                                                  ("cancelada", "Canceladas"), ("finalizada", "Finalizadas")], self.reiniciar)
        self.estado.grid(row=1, column=0, sticky="ew")

    def consultar(self) -> Any:
        return self.api.reservas()

    def visibles(self) -> list[dict[str, Any]]:
        return [r for r in self.datos or [] if self.estado.actual in (None, r["estado"])]

    def tarjeta(self, master: Any, reserva: dict[str, Any]) -> Any:
        tarjeta = Tarjeta(master)
        tarjeta.grid_columnconfigure(0, weight=1)
        Texto(tarjeta, reserva["codigo_comprobante"] or f"Reserva #{reserva['id']}", 13, True, T.PRIMARY).grid(
            row=0, column=0, sticky="ew", padx=(16, 6), pady=(14, 2))
        Etiqueta(tarjeta, reserva["estado"].capitalize()).grid(row=0, column=1, sticky="ne", padx=(0, 14), pady=(14, 0))
        Texto(tarjeta, reserva["cancha_nombre"] or "Cancha", 15, True).grid(row=1, column=0, columnspan=2, sticky="ew", padx=16)
        datos = [("pin", " · ".join(x for x in (reserva["sede"], reserva["ciudad"]) if x) or "Sin sede"),
                 ("clock", f"{fecha_hora(reserva['fecha_reserva'])} · {reserva['duracion']} h")]
        if self.mostrar_cliente:
            datos.insert(0, ("user", f"{reserva['nombre_cliente']} · {reserva['telefono_cliente']}"))
        for i, (icon, texto) in enumerate(datos):
            Dato(tarjeta, icon, texto).grid(row=2 + i, column=0, columnspan=2, sticky="ew", padx=16)
        ctk.CTkFrame(tarjeta, height=1, fg_color=T.OUTLINE).grid(row=6, column=0, columnspan=2, sticky="ew", padx=16, pady=8)
        Texto(tarjeta, cop(reserva["total_precio"]), 17, True).grid(row=7, column=0, sticky="ew", padx=16)
        Etiqueta(tarjeta, pagado(reserva)).grid(row=7, column=1, sticky="e", padx=(0, 14))
        pago = reserva.get("pago") or {}
        detalle = " · ".join(x for x in (pago.get("metodo_pago"), pago.get("codigo_transaccion")) if x)
        Texto(tarjeta, detalle or "Sin pago registrado", 11, color=T.MUTED).grid(
            row=8, column=0, columnspan=2, sticky="ew", padx=16)
        tarjeta.grid_rowconfigure(9, weight=1)
        if reserva["motivo_cancelacion"]:
            Texto(tarjeta, f"Motivo: {reserva['motivo_cancelacion']}", 12, color=T.ERROR).grid(
                row=9, column=0, columnspan=2, sticky="new", padx=16)
        acciones = Fila(tarjeta)
        acciones.grid(row=10, column=0, columnspan=2, sticky="ew", padx=16, pady=(10, 14))
        acciones.agregar(Boton(acciones, "Comprobante", lambda: comprobante(self, reserva), "borde", "receipt", 34, size=12))
        if reserva["estado"] in ("confirmada", "pendiente") and self._futura(reserva):
            acciones.agregar(Boton(acciones, "Cancelar", lambda: Cancelar(self, reserva), "peligro", "close", 34, size=12))
        return tarjeta

    @staticmethod
    def _futura(reserva: dict[str, Any]) -> bool:
        inicio = datetime.fromisoformat(reserva["fecha_reserva"].replace("Z", "+00:00"))
        if inicio.tzinfo is None:
            inicio = inicio.replace(tzinfo=BOGOTA)
        return inicio + timedelta(hours=reserva["duracion"]) > datetime.now(BOGOTA)


class Perfil(Pagina):
    titulo = "Mi perfil"
    subtitulo = "Datos de tu cuenta Onclick"

    def construir(self) -> None:
        usuario = self.app.usuario
        nombre = " ".join(x for x in (usuario.get("name"), usuario.get("senombre"), usuario.get("apellido"),
                                      usuario.get("seapellido")) if x)
        rejilla = Rejilla(self.cuerpo, 360, 2)
        rejilla.grid(row=0, column=0, sticky="ew")
        quien = rejilla.agregar(ctk.CTkFrame(rejilla, fg_color=T.PRIMARY, corner_radius=20))
        quien.grid_columnconfigure(0, weight=1)
        Avatar(quien, usuario.get("name"), usuario.get("apellido"), 88).grid(row=0, column=0, pady=(28, 10))
        Texto(quien, nombre, 19, True, "#FFFFFF", "center").grid(row=1, column=0, sticky="ew", padx=20)
        Etiqueta(quien, usuario.get("role", "Usuario")).grid(row=2, column=0, pady=(6, 28))
        datos = rejilla.agregar(Tarjeta(rejilla))
        datos.grid_columnconfigure(1, weight=1)
        Texto(datos, "Datos de la cuenta", 15, True).grid(row=0, column=0, columnspan=2, sticky="ew", padx=18, pady=(16, 6))
        for i, (icon, titulo, clave) in enumerate((("mail", "Correo electrónico", "email"), ("phone", "Teléfono", "telefono"),
                                                   ("home", "Dirección", "direccion"))):
            ctk.CTkLabel(datos, text="", image=icono(icon, T.PRIMARY, 20)).grid(row=1 + i * 2, column=0, rowspan=2, padx=(18, 12))
            Texto(datos, titulo, 11, color=T.MUTED).grid(row=1 + i * 2, column=1, sticky="ew", padx=(0, 18), pady=(6, 0))
            Texto(datos, usuario.get(clave) or "—", 14).grid(row=2 + i * 2, column=1, sticky="ew", padx=(0, 18), pady=(0, 6))
        Boton(datos, "Cerrar sesión", self.app.salir, "peligro", "logout", 42).grid(
            row=8, column=0, columnspan=2, sticky="ew", padx=18, pady=(12, 18))
