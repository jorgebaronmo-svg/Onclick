"""Ventana principal: barra superior, navegación adaptable y cambio de pantallas."""
from __future__ import annotations

import tkinter as tk
from typing import Any, Callable

import customtkinter as ctk

from . import tasks, theme as T, views_admin, views_client
from .api import ApiClient, ApiError
from .auth_view import VistaIngreso
from .images import icono, logo
from .widgets import Aviso, Boton, Texto, ancho_logico, confirmar, poner_icono

CORTE = 940  # Por debajo de este ancho la navegación pasa a modo compacto.

MENU_CLIENTE = (("inicio", "Inicio", "home", views_client.Inicio),
                ("reservas", "Mis reservas", "calendar", views_client.MisReservas),
                ("perfil", "Mi perfil", "user", views_client.Perfil))
MENU_ADMIN = (("dashboard", "Dashboard", "chart", views_admin.Dashboard),
              ("sedes", "Centros deportivos", "stadium", views_admin.Sedes),
              ("canchas", "Canchas", "ball", views_admin.Canchas),
              ("reservas", "Reservas", "calendar", views_admin.Reservas),
              ("pagos", "Pagos", "card", views_admin.Pagos),
              ("usuarios", "Usuarios / Roles", "users", views_admin.Usuarios),
              ("inicio", "Reservar cancha", "plus", views_client.Inicio),
              ("perfil", "Mi perfil", "user", views_client.Perfil))


class Aplicacion(ctk.CTk):
    def __init__(self, api: ApiClient | None = None) -> None:
        T.configurar()
        super().__init__(fg_color=T.BG)
        self.api = api or ApiClient()
        self.usuario: dict[str, Any] = {}
        self._municipios: list[dict[str, Any]] | None = None
        self.title("Onclick")
        poner_icono(self)
        escala = ctk.ScalingTracker.get_window_scaling(self)
        ancho = min(1240, int((self.winfo_screenwidth() - 40) / escala))
        alto = min(800, int((self.winfo_screenheight() - 100) / escala))
        self.geometry(f"{ancho}x{alto}+{max(0, (self.winfo_screenwidth() - round(ancho * escala)) // 2)}+20")
        self.minsize(420, 520)
        self.grid_columnconfigure(0, weight=1)
        self.grid_rowconfigure(0, weight=1)
        tasks.iniciar(self)
        self.vista: Any = None
        self.mostrar_ingreso()

    # --- Sesión ---
    def _cambiar(self, vista: Any) -> None:
        anterior, self.vista = self.vista, vista
        vista.grid(row=0, column=0, sticky="nsew")
        if anterior:
            anterior.destroy()

    def mostrar_ingreso(self, mensaje: tuple[str, str] | None = None) -> None:
        self.usuario = {}
        self._cambiar(VistaIngreso(self, mensaje))

    def entrar(self, usuario: dict[str, Any]) -> None:
        self.usuario = usuario
        self._cambiar(Marco(self))

    @property
    def es_admin(self) -> bool:
        return self.usuario.get("role") == "Administrador"

    def salir(self) -> None:
        def cerrar(_resultado: Any = None) -> None:
            self.api.olvidar_sesion()
            self.mostrar_ingreso(("Sesión cerrada.", "exito"))
        confirmar(self, "Cerrar sesión", "¿Deseas cerrar tu sesión? La próxima vez tendrás que ingresar con un código "
                  "de verificación nuevo.", "Cerrar sesión",
                  lambda: tasks.ejecutar(self, self.api.logout, cerrar, cerrar), peligro=True)

    # --- Peticiones ---
    def pedir(self, duenio: Any, trabajo: Callable[[], Any], exito: Callable[[Any], None],
              error: Callable[[Exception], None] | None = None) -> None:
        def fallo(exc: Exception) -> None:
            if isinstance(exc, ApiError) and exc.status == 401 and self.api.autenticado:
                self.api.olvidar_sesion()
                self.mostrar_ingreso(("Tu sesión terminó. Vuelve a iniciar sesión.", "alerta"))
                return
            if not isinstance(exc, ApiError):
                exc = ApiError("Ocurrió un error inesperado. Intenta de nuevo.")
            (error or (lambda e: self.notificar(str(e), "error")))(exc)
        tasks.ejecutar(duenio, trabajo, exito, fallo)

    def con_municipios(self, duenio: Any, usar: Callable[..., None], error: Callable[[Exception], None] | None = None
                       ) -> None:
        """Entrega la lista de municipios; se descarga una sola vez por sesión de uso."""
        def listo(datos: list[dict[str, Any]]) -> None:
            self._municipios = datos
            usar([(m["id"], f"{m['nombre']} ({m['departamento'] or 'Colombia'})") for m in datos])
        if self._municipios:
            listo(self._municipios)
        else:
            self.pedir(duenio, self.api.municipios, listo, error)

    def notificar(self, texto: str, tono: str = "exito") -> None:
        """Mensaje flotante que desaparece solo."""
        for hijo in self.winfo_children():
            if getattr(hijo, "es_notificacion", False):
                hijo.destroy()
        aviso = Aviso(self, texto, tono)
        aviso.configure(border_width=1, border_color=Aviso.TONOS[tono][1], corner_radius=0)
        aviso.es_notificacion = True
        ancho = min(520, ancho_logico(self) - 40)
        aviso.configure(width=ancho)
        ctk.CTkFrame(aviso, width=ancho, height=0, fg_color="transparent").grid(row=1, column=0, columnspan=2)
        aviso.place(relx=0.5, rely=1.0, y=-24, anchor="s")
        aviso.after(4500, aviso.destroy)


class Marco(ctk.CTkFrame):
    """Panel con barra lateral (administrador) o menú superior (cliente); en pantallas angostas se compacta."""

    def __init__(self, app: Aplicacion) -> None:
        super().__init__(app, fg_color=T.BG, corner_radius=0)
        self.app = app
        self.menu = MENU_ADMIN if app.es_admin else MENU_CLIENTE
        self.paginas: dict[str, Any] = {}
        self.actual = ""
        self.compacto: bool | None = None
        self.grid_columnconfigure(1, weight=1)
        self.grid_rowconfigure(1, weight=1)
        self.barra = ctk.CTkFrame(self, fg_color=T.PRIMARY, corner_radius=0)
        self.barra.grid(row=0, column=0, columnspan=2, sticky="ew")
        self.barra.grid_columnconfigure(1, weight=1)
        ctk.CTkLabel(self.barra, text="", image=logo(50)).grid(row=0, column=0, padx=(20, 12), pady=7)
        self.nombre = Texto(self.barra, "Panel Administrativo Onclick" if app.es_admin else "Onclick", 16, True, "#FFFFFF")
        self.nombre.grid(row=0, column=1, sticky="ew")
        self.enlaces = ctk.CTkFrame(self.barra, fg_color="transparent", width=0, height=0)
        self.enlaces.grid(row=0, column=2, padx=8)
        self.btn_salir = Boton(self.barra, "Cerrar sesión", app.salir, "barra", "logout", height=36)
        self.btn_salir.grid(row=0, column=3, padx=(8, 20))
        self.lateral = ctk.CTkFrame(self, fg_color=T.SURFACE, corner_radius=0, border_width=0)
        self.contenido = ctk.CTkFrame(self, fg_color=T.BG, corner_radius=0)
        self.contenido.grid(row=1, column=1, sticky="nsew")
        self.contenido.grid_columnconfigure(0, weight=1)
        self.contenido.grid_rowconfigure(0, weight=1)
        self.inferior = ctk.CTkFrame(self, fg_color=T.SURFACE, corner_radius=0)
        self.botones: dict[str, Any] = {}
        tk.Misc.bind(self, "<Configure>", self._medir, add="+")
        self._armar(ancho_logico(app) < CORTE)
        self.ir(self.menu[0][0])

    def _medir(self, evento: Any) -> None:
        compacto = ancho_logico(self, evento.width) < CORTE
        if evento.width > 50 and compacto != self.compacto:
            self._armar(compacto)

    def _armar(self, compacto: bool) -> None:
        self.compacto = compacto
        for marco in (self.enlaces, self.lateral, self.inferior):
            for hijo in marco.winfo_children():
                hijo.destroy()
        self.lateral.grid_forget()
        self.enlaces.grid_forget()
        self.inferior.grid_forget()
        self.botones.clear()
        self.btn_salir.configure(text="" if compacto else "Cerrar sesión", width=40 if compacto else 60)
        if self.app.es_admin:
            self._armar_lateral(compacto)
        elif compacto:
            self.inferior.grid(row=2, column=0, columnspan=2, sticky="ew")
            for i, (clave, texto, icon, _) in enumerate(self.menu):
                self.inferior.grid_columnconfigure(i, weight=1, uniform="n")
                self._boton(self.inferior, clave, texto, icon, compound="top", height=54, font=T.font(11, True)).grid(
                    row=0, column=i, sticky="ew", padx=10, pady=6)
        else:
            self.enlaces.grid(row=0, column=2, padx=8)
            for clave, texto, icon, _ in self.menu:
                self._boton(self.enlaces, clave, texto, icon, height=38).pack(side="left", padx=4)
        self._marcar()

    def _armar_lateral(self, compacto: bool) -> None:
        self.lateral.grid(row=1, column=0, sticky="ns")
        if not compacto:
            quien = ctk.CTkFrame(self.lateral, fg_color="transparent", width=214)
            quien.pack(fill="x", padx=16, pady=(18, 10))
            quien.grid_columnconfigure(0, weight=1)
            ctk.CTkFrame(quien, width=206, height=0, fg_color="transparent").grid(row=0, column=0)
            Texto(quien, f"{self.app.usuario.get('name', '')} {self.app.usuario.get('apellido', '')}", 14, True).grid(
                row=1, column=0, sticky="ew")
            Texto(quien, self.app.usuario.get("role", ""), 12, color=T.MUTED).grid(row=2, column=0, sticky="ew")
            ctk.CTkFrame(self.lateral, height=1, fg_color=T.OUTLINE).pack(fill="x", padx=16, pady=(0, 10))
        for clave, texto, icon, _ in self.menu:
            boton = self._boton(self.lateral, clave, "" if compacto else f"  {texto}", icon, height=44,
                                anchor="center" if compacto else "w", width=46 if compacto else 206)
            boton.pack(fill="x", padx=10, pady=(10 if compacto and clave == self.menu[0][0] else 2, 2))

    def _boton(self, master: Any, clave: str, texto: str, icon: str, **opciones: Any) -> ctk.CTkButton:
        base = {"font": T.font(13, True), "corner_radius": 10, "width": 40, "cursor": "hand2"}
        boton = ctk.CTkButton(master, text=texto, command=lambda: self.ir(clave), **{**base, **opciones})
        self.botones[clave] = (boton, icon)
        return boton

    def _marcar(self) -> None:
        arriba = not self.app.es_admin and not self.compacto
        abajo = not self.app.es_admin and self.compacto
        for clave, (boton, icon) in self.botones.items():
            activo = clave == self.actual
            if arriba:
                fondo, color, encima = (T.PRIMARY_DARK if activo else T.PRIMARY), "#FFFFFF", T.PRIMARY_HOVER
            elif abajo:
                fondo, color, encima = (T.PRIMARY_SOFT if activo else T.SURFACE), (T.PRIMARY if activo else T.MUTED), T.PRIMARY_SOFT
            else:
                fondo, color, encima = ((T.PRIMARY, "#FFFFFF", T.PRIMARY_HOVER) if activo else
                                        (T.SURFACE, T.MUTED, T.PRIMARY_SOFT))
            boton.configure(fg_color=fondo, text_color=color, hover_color=encima, image=icono(icon, color, 20))

    def ir(self, clave: str, **datos: Any) -> None:
        if clave not in self.paginas:
            if clave == "reservar":
                clase = views_client.Reservar
            else:
                clase = next(c for k, _, _, c in self.menu if k == clave)
            self.paginas[clave] = clase(self, self.contenido)
        for pagina in self.paginas.values():
            pagina.grid_forget()
        self.actual = clave
        self._marcar()
        pagina = self.paginas[clave]
        pagina.grid(row=0, column=0, sticky="nsew")
        if datos:
            pagina.abrir(**datos)
        pagina.refrescar()

    # Las pantallas usan el marco como si fuera la aplicación.
    @property
    def api(self) -> ApiClient:
        return self.app.api

    @property
    def usuario(self) -> dict[str, Any]:
        return self.app.usuario

    @property
    def es_admin(self) -> bool:
        return self.app.es_admin

    def pedir(self, *args: Any) -> None:
        self.app.pedir(*args)

    def notificar(self, *args: Any) -> None:
        self.app.notificar(*args)

    def con_municipios(self, *args: Any) -> None:
        self.app.con_municipios(*args)

    def salir(self) -> None:
        self.app.salir()
