"""Ingreso con verificación en dos pasos, registro y recuperación de contraseña."""
from __future__ import annotations

import re
from typing import Any

import customtkinter as ctk

from . import theme as T
from .images import logo
from .widgets import Aviso, Boton, Buscador, Campo, Desplazable, Dialogo, Tarjeta, Texto

CORREO = re.compile(r"^[^@\s]+@[^@\s.]+(?:\.[^@\s.]+)+$")
REGLA_CLAVE = "Mín. 8 caracteres, con mayúscula, minúscula y número."


def clave_invalida(clave: str, confirmacion: str) -> str | None:
    if len(clave) < 8 or not (re.search(r"[a-zñ]", clave) and re.search(r"[A-ZÑ]", clave) and re.search(r"\d", clave)):
        return "La contraseña debe tener mínimo 8 caracteres, con mayúscula, minúscula y número."
    return None if clave == confirmacion else "Las contraseñas no coinciden."


class VistaIngreso(ctk.CTkFrame):
    def __init__(self, app: Any, mensaje: tuple[str, str] | None = None) -> None:
        super().__init__(app, fg_color=T.BG, corner_radius=0)
        self.app, self.api = app, app.api
        self.grid_columnconfigure(0, weight=1)
        self.grid_rowconfigure(0, weight=1)
        pagina = Desplazable(self)
        pagina.grid(row=0, column=0, sticky="nsew")
        banda = ctk.CTkFrame(pagina, fg_color=T.PRIMARY, corner_radius=26)
        banda.grid(row=0, column=0, sticky="ew", padx=10, pady=(4, 0))
        banda.grid_columnconfigure(0, weight=1)
        ctk.CTkLabel(banda, text="", image=logo(104)).grid(row=0, column=0, pady=(22, 6))
        self.titulo = Texto(banda, "", 25, True, "#FFFFFF", "center")
        self.titulo.grid(row=1, column=0, sticky="ew", padx=24)
        self.detalle = Texto(banda, "", 13, color="#DCE8E3", anchor="center")
        self.detalle.grid(row=2, column=0, sticky="ew", padx=24, pady=(4, 26))
        self.tarjeta = Tarjeta(pagina, width=460)
        self.tarjeta.grid(row=1, column=0, pady=(18, 8), padx=16)
        self.pie = ctk.CTkFrame(pagina, fg_color="transparent")
        self.pie.grid(row=2, column=0, sticky="ew", padx=24, pady=(2, 20))
        self.pie.grid_columnconfigure(0, weight=1)
        self.reloj: str | None = None
        self.mostrar_login(mensaje)

    # --- Armado común ---
    def _limpiar(self, titulo: str, detalle: str, mensaje: tuple[str, str] | None = None) -> None:
        if self.reloj:
            self.after_cancel(self.reloj)
            self.reloj = None
        for marco in (self.tarjeta, self.pie):
            for hijo in marco.winfo_children():
                hijo.destroy()
        self.titulo.configure(text=titulo)
        self.detalle.configure(text=detalle)
        # Un separador fija el ancho de la tarjeta sin impedir que crezca hacia abajo.
        ctk.CTkFrame(self.tarjeta, width=410, height=0, fg_color="transparent").grid(row=0, column=0, padx=24, pady=(8, 0))
        self.tarjeta.grid_columnconfigure(0, weight=1)
        self.fila, self.aviso = 2, None
        if mensaje:
            self.avisar(*mensaje)

    def _poner(self, widget: Any, arriba: int = 6) -> Any:
        widget.grid(row=self.fila, column=0, sticky="ew", padx=24, pady=(arriba, 6))
        self.fila += 1
        return widget

    def avisar(self, texto: str, tono: str = "error") -> None:
        if self.aviso:
            self.aviso.destroy()
        self.aviso = Aviso(self.tarjeta, texto, tono)
        self.aviso.grid(row=1, column=0, sticky="ew", padx=24, pady=(12, 4))

    def _enlace(self, master: Any, texto: str, comando: Any) -> ctk.CTkButton:
        return ctk.CTkButton(master, text=texto, command=comando, fg_color="transparent", hover_color=T.PRIMARY_SOFT,
                             text_color=T.PRIMARY, font=T.font(13, True), height=30, width=40, corner_radius=8,
                             cursor="hand2")

    # --- Paso 1: correo y contraseña ---
    def mostrar_login(self, mensaje: tuple[str, str] | None = None) -> None:
        self._limpiar("Bienvenido de nuevo", "Inicia sesión para reservar tu cancha sintética en segundos.\n"
                      "Te enviaremos un código de verificación por correo.", mensaje)
        self.correo = self._poner(Campo(self.tarjeta, "Correo electrónico", "jugador@ejemplo.com"), 10)
        self.clave = self._poner(Campo(self.tarjeta, "Contraseña", "Tu contraseña", secreto=True))
        self._enlace(self.tarjeta, "¿Olvidaste tu contraseña?", self._recuperar).grid(
            row=self.fila, column=0, sticky="e", padx=20)
        self.fila += 1
        self.btn = self._poner(Boton(self.tarjeta, "Iniciar sesión", self._entrar, height=46, size=14), 8)
        self.btn.grid_configure(pady=(8, 22))
        fila = ctk.CTkFrame(self.pie, fg_color="transparent")
        fila.grid(row=0, column=0)
        ctk.CTkLabel(fila, text="¿Aún no tienes cuenta?", font=T.font(13), text_color=T.MUTED).pack(side="left")
        self._enlace(fila, "Crear cuenta", lambda: Registro(self)).pack(side="left", padx=4)
        Texto(self.pie, "Si es el primer acceso en unos minutos, el servidor puede tardar hasta 45 segundos mientras "
              "despierta.", 11, color=T.MUTED, anchor="center").grid(row=1, column=0, sticky="ew", pady=(4, 0))
        for campo in (self.correo, self.clave):
            campo.entrada.bind("<Return>", lambda _e: self._entrar())
        self.after(200, self.correo.entrada.focus_set)

    def _entrar(self) -> None:
        if self.btn.cget("state") == "disabled":
            return
        correo, clave = self.correo.valor().lower(), self.clave.entrada.get()
        if not CORREO.match(correo) or not clave:
            self.avisar("Escribe un correo válido y tu contraseña.")
            return
        self.btn.ocupado("Enviando código…")

        def listo(data: dict) -> None:
            tono = "info" if data.get("mail_sent") else "alerta"
            self.mostrar_codigo(data.get("email", correo), int(data.get("expires_in_minutes", 10)),
                                (data.get("message", ""), tono))

        def fallo(exc: Exception) -> None:
            self.btn.ocupado(None)
            self.avisar(str(exc))
        self.app.pedir(self, lambda: self.api.login(correo, clave), listo, fallo)

    def _recuperar(self) -> None:
        Recuperar(self, self.correo.valor())

    # --- Paso 2: código de 6 dígitos ---
    def mostrar_codigo(self, correo: str, minutos: int, mensaje: tuple[str, str] | None = None) -> None:
        self._limpiar("Verificación en dos pasos", f"Escribe el código que enviamos a {correo}", mensaje)
        self.destino, self.vigencia, self.espera = correo, minutos * 60, 60
        self._poner(Texto(self.tarjeta, "Ingresa el código de 6 dígitos", 15, True, anchor="center"), 12)
        self.codigo = self._poner(ctk.CTkEntry(
            self.tarjeta, height=58, corner_radius=12, border_width=1, justify="center", font=T.font(28, True),
            fg_color=T.SURFACE, border_color=T.OUTLINE, text_color=T.PRIMARY_DARK))
        self.codigo.bind("<KeyRelease>", self._teclear)
        self.codigo.bind("<Return>", lambda _e: self._verificar())
        self.tiempo = self._poner(Texto(self.tarjeta, "", 12, color=T.MUTED, anchor="center"))
        self.btn = self._poner(Boton(self.tarjeta, "Verificar e ingresar", self._verificar, height=46, size=14))
        self.reenviar = self._poner(Boton(self.tarjeta, "Reenviar código", self._reenviar, "borde", "refresh", height=42))
        self._poner(Texto(self.tarjeta, "Revisa también Spam o Promociones. Si reenvías, usa siempre el código más "
                          "reciente.", 11, color=T.MUTED, anchor="center")).grid_configure(pady=(6, 18))
        self._enlace(self.pie, "Volver a iniciar sesión", self.mostrar_login).grid(row=0, column=0)
        self.after(200, self.codigo.focus_set)
        self._latido()

    def _latido(self) -> None:
        self.vigencia, self.espera = max(0, self.vigencia - 1), max(0, self.espera - 1)
        self.tiempo.configure(
            text=f"Vigencia restante: {self.vigencia // 60:02d}:{self.vigencia % 60:02d}" if self.vigencia else
            "Código vencido. Solicita uno nuevo.", text_color=T.MUTED if self.vigencia else T.ERROR)
        self.reenviar.configure(text=f"Reenviar código ({self.espera} s)" if self.espera else "Reenviar código",
                                state="disabled" if self.espera else "normal")
        self.reloj = self.after(1000, self._latido)

    def _teclear(self, _evento: Any) -> None:
        texto = self.codigo.get()
        limpio = re.sub(r"\D", "", texto)[:6]
        if limpio != texto:
            self.codigo.delete(0, "end")
            self.codigo.insert(0, limpio)

    def _verificar(self) -> None:
        if self.btn.cget("state") == "disabled":
            return
        codigo = self.codigo.get()
        if len(codigo) != 6:
            self.avisar("El código tiene 6 dígitos.")
            return
        self.btn.ocupado("Verificando…")

        def fallo(exc: Exception) -> None:
            self.btn.ocupado(None)
            self.avisar(str(exc))
        self.app.pedir(self, lambda: self.api.verify(self.destino, codigo), self.app.entrar, fallo)

    def _reenviar(self) -> None:
        self.espera = 60

        def listo(data: dict) -> None:
            if data.get("mail_sent"):
                self.vigencia = int(data.get("expires_in_minutes", 10)) * 60
            self.avisar(data.get("message", ""), "exito" if data.get("mail_sent") else "alerta")

        def fallo(exc: Exception) -> None:
            self.espera = int(getattr(exc, "data", {}).get("retry_after_seconds", 0))
            self.avisar(str(exc))
        self.app.pedir(self, lambda: self.api.resend(self.destino), listo, fallo)


class Registro(Dialogo):
    def __init__(self, vista: VistaIngreso) -> None:
        super().__init__(vista, "Crear cuenta", 520, 720)
        self.vista = vista
        cuerpo = self.cuerpo
        self.campos = {}
        for clave, titulo, ejemplo in (
                ("name", "Nombre *", ""), ("senombre", "Segundo nombre", "Opcional"), ("apellido", "Apellido *", ""),
                ("seapellido", "Segundo apellido", "Opcional"), ("telefono", "Teléfono *", "3001234567"),
                ("direccion", "Dirección *", "Calle 5 # 10-20")):
            self.campos[clave] = self.poner(Campo(cuerpo, titulo, ejemplo))
        self.municipio = self.poner(Buscador(cuerpo, "Municipio *"))
        self.campos["email"] = self.poner(Campo(cuerpo, "Correo electrónico *", "jugador@ejemplo.com"))
        self.campos["password"] = self.poner(Campo(cuerpo, "Contraseña *", secreto=True))
        self.poner(Texto(cuerpo, REGLA_CLAVE, 11, color=T.MUTED), 0)
        self.campos["password_confirmation"] = self.poner(Campo(cuerpo, "Confirmar contraseña *", secreto=True))
        self.btn = self.boton("Crear cuenta", self._enviar)
        self.boton("Cancelar", self.destroy, "suave")
        vista.app.con_municipios(self, self.municipio.cargar, lambda exc: self.error(str(exc)))

    def _enviar(self) -> None:
        datos: dict[str, Any] = {k: c.valor() for k, c in self.campos.items() if not k.startswith("password")}
        clave = self.campos["password"].entrada.get()
        confirmacion = self.campos["password_confirmation"].entrada.get()
        datos["email"] = datos["email"].lower()
        if not all(datos[k] for k in ("name", "apellido", "telefono", "direccion")):
            return self.error("Completa los campos marcados con *.")
        if self.municipio.elegido is None:
            return self.error("Busca y selecciona tu municipio en la lista.")
        if not CORREO.match(datos["email"]):
            return self.error("Escribe un correo válido.")
        if problema := clave_invalida(clave, confirmacion):
            return self.error(problema)
        datos.update(municipio_id=self.municipio.elegido, password=clave, password_confirmation=confirmacion)
        self.btn.ocupado("Creando cuenta…")

        def listo(_data: dict) -> None:
            self.destroy()
            self.vista.mostrar_login(("Cuenta creada. Ya puedes iniciar sesión.", "exito"))
            self.vista.correo.entrada.insert(0, datos["email"])

        def fallo(exc: Exception) -> None:
            self.btn.ocupado(None)
            self.error(str(exc))
        self.vista.app.pedir(self, lambda: self.vista.api.register(datos), listo, fallo)


class Recuperar(Dialogo):
    def __init__(self, vista: VistaIngreso, correo: str) -> None:
        super().__init__(vista, "Recuperar contraseña", 460, 380)
        self.vista = vista
        self.poner(Texto(self.cuerpo, "Te enviaremos un código de 6 dígitos a tu correo registrado.", 13, color=T.MUTED))
        self.correo = self.poner(Campo(self.cuerpo, "Correo electrónico", "jugador@ejemplo.com", correo))
        self.btn = self.boton("Enviar código", self._pedir_codigo)
        self.cancelar = self.boton("Cancelar", self.destroy, "suave")

    def _fallo(self, exc: Exception) -> None:
        self.btn.ocupado(None)
        self.error(str(exc))

    def _pedir_codigo(self) -> None:
        correo = self.correo.valor()
        if not CORREO.match(correo):
            return self.error("Escribe un correo válido.")
        self.btn.ocupado("Enviando…")
        self.vista.app.pedir(self, lambda: self.vista.api.forgot(correo), self._pedir_clave, self._fallo)

    def _pedir_clave(self, data: dict) -> None:
        escala = ctk.ScalingTracker.get_window_scaling(self)
        self.geometry(f"460x{min(600, int((self.winfo_screenheight() - 90) / escala))}")
        self.correo.entrada.configure(state="disabled")
        self.poner(Aviso(self.cuerpo, data.get("message", ""), "info" if data.get("mail_sent") else "alerta"))
        self.codigo = self.poner(Campo(self.cuerpo, "Código de 6 dígitos", "000000"))
        self.clave = self.poner(Campo(self.cuerpo, "Nueva contraseña", secreto=True))
        self.poner(Texto(self.cuerpo, REGLA_CLAVE, 11, color=T.MUTED), 0)
        self.confirmacion = self.poner(Campo(self.cuerpo, "Confirmar contraseña", secreto=True))
        self.btn.destroy()
        self.cancelar.destroy()
        self.btn = self.boton("Actualizar contraseña", self._guardar)
        self.boton("Cancelar", self.destroy, "suave")

    def _guardar(self) -> None:
        clave, confirmacion = self.clave.entrada.get(), self.confirmacion.entrada.get()
        if not re.fullmatch(r"\d{6}", self.codigo.valor()):
            return self.error("El código tiene 6 dígitos.")
        if problema := clave_invalida(clave, confirmacion):
            return self.error(problema)
        correo, codigo = self.correo.valor(), self.codigo.valor()
        self.btn.ocupado("Guardando…")

        def listo(data: dict) -> None:
            self.destroy()
            self.vista.avisar(data.get("message", "Contraseña actualizada."), "exito")
        self.vista.app.pedir(self, lambda: self.vista.api.reset(correo, codigo, clave, confirmacion), listo, self._fallo)
