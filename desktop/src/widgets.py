"""Componentes compartidos por todas las pantallas."""
from __future__ import annotations

import tkinter as tk
from typing import Any, Callable, Sequence

import customtkinter as ctk

from . import theme as T
from .config import ASSETS
from .images import icono


def ancho_logico(widget: Any, pixeles: int | None = None) -> float:
    """Ancho en unidades de diseño, sin el zoom de pantalla de Windows."""
    return (pixeles or widget.winfo_width()) / ctk.ScalingTracker.get_widget_scaling(widget)


class Texto(ctk.CTkLabel):
    """Etiqueta que parte el texto en varias líneas según el espacio: nunca se corta."""

    def __init__(self, master: Any, text: str, size: int = 13, bold: bool = False, color: str = T.TEXT,
                 anchor: str = "w", **kwargs: Any) -> None:
        justify = {"w": "left", "center": "center", "e": "right"}[anchor]
        super().__init__(master, text=text, font=T.font(size, bold), text_color=color, anchor=anchor,
                         justify=justify, height=size + 7, wraplength=180, **kwargs)
        self._ultimo = 0
        tk.Misc.bind(self, "<Configure>", self._ajustar, add="+")

    def _ajustar(self, evento: Any) -> None:
        if abs(evento.width - self._ultimo) > 3:
            self._ultimo = evento.width
            self.configure(wraplength=max(40, int(ancho_logico(self, evento.width)) - 4))


class Tarjeta(ctk.CTkFrame):
    def __init__(self, master: Any, **kwargs: Any) -> None:
        opciones = {"fg_color": T.SURFACE, "corner_radius": 16, "border_width": 1, "border_color": T.OUTLINE}
        super().__init__(master, **{**opciones, **kwargs})


_ESTILOS = {
    "primario": (T.PRIMARY, T.PRIMARY_HOVER, "#FFFFFF", T.PRIMARY),
    "borde": (T.SURFACE, T.PRIMARY_SOFT, T.PRIMARY, T.PRIMARY),
    "peligro": (T.SURFACE, T.ERROR_SOFT, T.ERROR, T.ERROR),
    "acento": (T.ACCENT, "#E0A714", T.TEXT, T.ACCENT),
    "suave": (T.PRIMARY_SOFT, T.OUTLINE, T.PRIMARY, T.PRIMARY_SOFT),
    "barra": (T.PRIMARY, T.PRIMARY_HOVER, "#FFFFFF", "#FFFFFF"),
}


class Boton(ctk.CTkButton):
    """Botón redondeado con los mismos estilos de la web y el móvil."""

    def __init__(self, master: Any, text: str, command: Callable[[], Any], estilo: str = "primario",
                 icon: str | None = None, height: int = 38, width: int = 60, size: int = 13, **kwargs: Any) -> None:
        fondo, encima, texto, borde = _ESTILOS[estilo]
        self._texto = text
        super().__init__(
            master, text=text, command=command, height=height, width=width, corner_radius=height // 2,
            font=T.font(size, True), fg_color=fondo, hover_color=encima, text_color=texto, border_color=borde,
            border_width=1, text_color_disabled="#A9B8B2" if estilo == "primario" else T.MUTED, cursor="hand2",
            image=icono(icon, texto, size + 3) if icon else None, **kwargs)

    def ocupado(self, mensaje: str | None) -> None:
        """Bloquea el botón mientras hay una petición en curso; con None lo restablece."""
        self.configure(text=mensaje or self._texto, state="disabled" if mensaje else "normal")


class Etiqueta(ctk.CTkLabel):
    """Etiqueta redondeada de estado."""

    def __init__(self, master: Any, text: str, colores: tuple[str, str] | None = None) -> None:
        fondo, texto = colores or T.estado(text)
        super().__init__(master, text=text, font=T.font(11, True), fg_color=fondo, text_color=texto,
                         corner_radius=11, height=22, padx=9)


class Avatar(ctk.CTkFrame):
    """Círculo amarillo con las iniciales de la persona."""

    def __init__(self, master: Any, nombre: str | None, apellido: str | None, lado: int) -> None:
        super().__init__(master, width=lado, height=lado, corner_radius=lado // 2, fg_color=T.ACCENT)
        iniciales = "".join(x[0] for x in (nombre, apellido) if x).upper()
        ctk.CTkLabel(self, text=iniciales, font=T.font(lado // 3, True), text_color=T.TEXT, height=10).place(
            relx=0.5, rely=0.5, anchor="center")


class Dato(ctk.CTkFrame):
    """Línea con ícono y texto."""

    def __init__(self, master: Any, icon: str, text: str, size: int = 12, color: str = T.MUTED) -> None:
        super().__init__(master, fg_color="transparent")
        self.grid_columnconfigure(1, weight=1)
        ctk.CTkLabel(self, text="", image=icono(icon, T.PRIMARY, size + 3), width=size + 5,
                     height=size + 7).grid(row=0, column=0, sticky="n", padx=(0, 6))
        Texto(self, text, size, color=color).grid(row=0, column=1, sticky="ew")


class Aviso(ctk.CTkFrame):
    """Mensaje en línea: información, éxito o error."""

    TONOS = {"info": (T.PRIMARY_SOFT, T.PRIMARY, "info"), "exito": (T.SUCCESS_SOFT, T.SUCCESS, "check"),
             "error": (T.ERROR_SOFT, T.ERROR, "alert"), "alerta": (T.WARNING_SOFT, T.WARNING, "alert")}

    def __init__(self, master: Any, text: str, tono: str = "info") -> None:
        fondo, color, icon = self.TONOS[tono]
        super().__init__(master, fg_color=fondo, corner_radius=12)
        self.grid_columnconfigure(1, weight=1)
        ctk.CTkLabel(self, text="", image=icono(icon, color, 18), width=20).grid(row=0, column=0, padx=(14, 8), pady=10)
        Texto(self, text, 12, color=color).grid(row=0, column=1, sticky="ew", padx=(0, 14), pady=10)


class Rejilla(ctk.CTkFrame):
    """Reparte sus elementos en tantas columnas como quepan, igual que una rejilla web."""

    def __init__(self, master: Any, minimo: int = 280, maximo: int = 6, espacio: int = 14) -> None:
        super().__init__(master, fg_color="transparent")
        self.minimo, self.maximo, self.espacio = minimo, maximo, espacio
        self.elementos: list[Any] = []
        self.columnas = 0
        tk.Misc.bind(self, "<Configure>", self._cambio, add="+")

    def agregar(self, widget: Any) -> Any:
        self.elementos.append(widget)
        if self.columnas:
            self._ubicar(len(self.elementos) - 1)
        return widget

    def vaciar(self) -> None:
        for widget in self.elementos:
            widget.destroy()
        self.elementos.clear()

    def _ubicar(self, indice: int) -> None:
        fila, columna = divmod(indice, self.columnas)
        margen = self.espacio // 2
        self.elementos[indice].grid(row=fila, column=columna, sticky="nsew", padx=margen, pady=margen)

    def _cambio(self, evento: Any) -> None:
        columnas = max(1, min(self.maximo, int(ancho_logico(self, evento.width) // self.minimo)))
        if columnas == self.columnas:
            return
        for columna in range(max(columnas, self.columnas)):
            activa = columna < columnas
            self.grid_columnconfigure(columna, weight=1 if activa else 0, uniform="r" if activa else "")
        self.columnas = columnas
        for indice in range(len(self.elementos)):
            self._ubicar(indice)


class Fila(ctk.CTkFrame):
    """Elementos en línea que bajan al siguiente renglón cuando no caben (filtros y acciones)."""

    def __init__(self, master: Any, espacio: int = 8) -> None:
        super().__init__(master, fg_color="transparent", height=1)
        self.espacio = espacio
        self.elementos: list[Any] = []
        self._espera: str | None = None
        tk.Misc.bind(self, "<Configure>", lambda _e: self._programar(), add="+")

    def agregar(self, widget: Any) -> Any:
        self.elementos.append(widget)
        self._programar()
        return widget

    def vaciar(self) -> None:
        for widget in self.elementos:
            widget.destroy()
        self.elementos.clear()

    def _programar(self) -> None:
        if self._espera is None:
            self._espera = self.after_idle(self._ubicar)

    def _ubicar(self) -> None:
        self._espera = None
        escala = ctk.ScalingTracker.get_widget_scaling(self)
        disponible, x, y, alto = self.winfo_width(), 0, 0, 0
        if disponible < 20:
            return
        separacion = round(self.espacio * escala)
        for widget in self.elementos:
            ancho = widget.winfo_reqwidth()
            if x and x + ancho > disponible:
                x, y, alto = 0, y + alto + separacion, 0
            widget.place(x=x / escala, y=y / escala)
            x += ancho + separacion
            alto = max(alto, widget.winfo_reqheight())
        self.configure(height=max(1, (y + alto) / escala))


class Filtros(Fila):
    """Fichas de selección única, como los filtros de la aplicación móvil."""

    def __init__(self, master: Any, opciones: Sequence[tuple[Any, str]], al_elegir: Callable[[Any], None],
                 actual: Any = None) -> None:
        super().__init__(master)
        self.al_elegir = al_elegir
        self.botones: dict[Any, ctk.CTkButton] = {}
        for valor, texto in opciones:
            self.botones[valor] = self.agregar(ctk.CTkButton(
                self, text=texto, width=40, height=34, corner_radius=17, border_width=1, font=T.font(12, True),
                cursor="hand2", command=lambda v=valor: self.elegir(v)))
        self.marcar(actual)

    def marcar(self, valor: Any) -> None:
        self.actual = valor
        for clave, boton in self.botones.items():
            activo = clave == valor
            boton.configure(fg_color=T.PRIMARY if activo else T.SURFACE, border_color=T.PRIMARY if activo else T.OUTLINE,
                            text_color="#FFFFFF" if activo else T.TEXT,
                            hover_color=T.PRIMARY_HOVER if activo else T.PRIMARY_SOFT)

    def elegir(self, valor: Any) -> None:
        self.marcar(valor)
        self.al_elegir(valor)


class Campo(ctk.CTkFrame):
    """Campo de texto con título; admite contraseña con botón para mostrarla."""

    def __init__(self, master: Any, titulo: str, ejemplo: str = "", valor: str = "", secreto: bool = False,
                 fondo: str = "transparent") -> None:
        super().__init__(master, fg_color=fondo)
        self.grid_columnconfigure(0, weight=1)
        Texto(self, titulo, 12, True).grid(row=0, column=0, columnspan=2, sticky="ew", pady=(0, 3))
        self.entrada = ctk.CTkEntry(
            self, placeholder_text=ejemplo or None, height=40, corner_radius=10, border_width=1, font=T.font(13),
            fg_color=T.SURFACE, border_color=T.OUTLINE, text_color=T.TEXT, placeholder_text_color="#8A9892",
            show="•" if secreto else "")
        self.entrada.grid(row=1, column=0, sticky="ew")
        self.entrada.bind("<FocusIn>", lambda _e: self.entrada.configure(border_color=T.PRIMARY), add="+")
        self.entrada.bind("<FocusOut>", lambda _e: self.entrada.configure(border_color=T.OUTLINE), add="+")
        if valor:
            self.entrada.insert(0, valor)
        if secreto:
            self.ojo = ctk.CTkButton(self, text="", image=icono("eye", T.MUTED, 18), width=40, height=40,
                                     corner_radius=10, fg_color=T.SURFACE_ALT, hover_color=T.PRIMARY_SOFT,
                                     command=self._alternar, cursor="hand2")
            self.ojo.grid(row=1, column=1, padx=(6, 0))

    def _alternar(self) -> None:
        visible = self.entrada.cget("show") == ""
        self.entrada.configure(show="•" if visible else "")
        self.ojo.configure(image=icono("eye", T.MUTED if visible else T.PRIMARY, 18))

    def valor(self) -> str:
        return self.entrada.get().strip()


class Buscador(Campo):
    """Campo que filtra una lista larga (por ejemplo, los municipios de Colombia)."""

    def __init__(self, master: Any, titulo: str, opciones: Sequence[tuple[Any, str]] = (), actual: Any = None) -> None:
        super().__init__(master, titulo, "Escribe para buscar…")
        self.elegido: Any = None
        self.lista = ctk.CTkFrame(self, fg_color=T.SURFACE, border_width=1, border_color=T.OUTLINE, corner_radius=10)
        self.lista.grid_columnconfigure(0, weight=1)
        self.opciones: list[tuple[Any, str]] = []
        self.entrada.bind("<KeyRelease>", self._filtrar, add="+")
        self.cargar(opciones, actual)

    def cargar(self, opciones: Sequence[tuple[Any, str]], actual: Any = None) -> None:
        self.opciones = list(opciones)
        texto = next((t for v, t in self.opciones if v == actual), None)
        if texto:
            self._elegir(actual, texto)

    @staticmethod
    def _simple(texto: str) -> str:
        return texto.lower().translate(str.maketrans("áéíóúü", "aeiouu"))

    def _filtrar(self, evento: Any) -> None:
        if evento.keysym in ("Tab", "Shift_L", "Shift_R"):
            return
        self.elegido = None
        for hijo in self.lista.winfo_children():
            hijo.destroy()
        busqueda = self._simple(self.valor())
        # Primero los que empiezan por lo escrito: «cali» debe mostrar Cali antes que Alcalá.
        hallados = sorted((o for o in self.opciones if busqueda in self._simple(o[1])),
                          key=lambda o: not self._simple(o[1]).startswith(busqueda))[:6] if busqueda else []
        if not hallados:
            self.lista.grid_forget()
            return
        for fila, (valor, texto) in enumerate(hallados):
            ctk.CTkButton(self.lista, text=texto, anchor="w", height=32, corner_radius=8, fg_color="transparent",
                          hover_color=T.PRIMARY_SOFT, text_color=T.TEXT, font=T.font(12), cursor="hand2",
                          command=lambda v=valor, t=texto: self._elegir(v, t)).grid(row=fila, column=0, sticky="ew",
                                                                                   padx=5, pady=2)
        self.lista.grid(row=2, column=0, sticky="ew", pady=(4, 0))

    def _elegir(self, valor: Any, texto: str) -> None:
        self.elegido = valor
        self.entrada.delete(0, "end")
        self.entrada.insert(0, texto)
        self.lista.grid_forget()


class Desplazable(ctk.CTkScrollableFrame):
    def __init__(self, master: Any, fondo: str = T.BG) -> None:
        super().__init__(master, fg_color=fondo, corner_radius=0, scrollbar_button_color=T.OUTLINE,
                         scrollbar_button_hover_color=T.PRIMARY)
        self.grid_columnconfigure(0, weight=1)

    def arriba(self) -> None:
        self._parent_canvas.yview_moveto(0)


class Pagina(ctk.CTkFrame):
    """Pantalla con encabezado fijo, acciones y contenido desplazable."""

    titulo = ""
    subtitulo = ""

    def __init__(self, app: Any, master: Any) -> None:
        super().__init__(master, fg_color=T.BG, corner_radius=0)
        self.app = app
        self.api = app.api
        self.grid_columnconfigure(0, weight=1)
        self.grid_rowconfigure(1, weight=1)
        cabecera = ctk.CTkFrame(self, fg_color="transparent")
        cabecera.grid(row=0, column=0, sticky="ew", padx=24, pady=(18, 8))
        cabecera.grid_columnconfigure(0, weight=1)
        self.lbl_titulo = Texto(cabecera, self.titulo, 22, True, T.PRIMARY_DARK)
        self.lbl_titulo.grid(row=0, column=0, sticky="ew")
        self.lbl_subtitulo = Texto(cabecera, self.subtitulo, 12, color=T.MUTED)
        self.lbl_subtitulo.grid(row=1, column=0, sticky="ew")
        self.acciones = ctk.CTkFrame(cabecera, fg_color="transparent", width=0, height=0)
        self.acciones.grid(row=0, column=1, rowspan=2, padx=(12, 0))
        self._abajo = False
        tk.Misc.bind(cabecera, "<Configure>", self._acomodar, add="+")
        self.cuerpo = Desplazable(self)
        self.cuerpo.grid(row=1, column=0, sticky="nsew", padx=(12, 4), pady=(0, 6))
        self.construir()

    def _acomodar(self, evento: Any) -> None:
        """Si el título queda sin espacio, los botones bajan a una segunda línea."""
        abajo = evento.width - self.acciones.winfo_reqwidth() < 250 * ctk.ScalingTracker.get_window_scaling(self)
        if abajo != self._abajo:
            self._abajo = abajo
            if abajo:
                self.acciones.grid(row=2, column=0, columnspan=2, rowspan=1, padx=0, pady=(8, 0), sticky="w")
            else:
                self.acciones.grid(row=0, column=1, columnspan=1, rowspan=2, padx=(12, 0), pady=0, sticky="")

    def accion(self, texto: str, comando: Callable[[], Any], estilo: str = "borde", icon: str | None = None) -> Boton:
        boton = Boton(self.acciones, texto, comando, estilo, icon)
        boton.pack(side="left", padx=(8, 0))
        return boton

    def construir(self) -> None:
        raise NotImplementedError

    def refrescar(self) -> None:
        """Se llama cada vez que la pantalla se muestra."""

    def pedir(self, trabajo: Callable[[], Any], exito: Callable[[Any], None],
              error: Callable[[Exception], None] | None = None) -> None:
        self.app.pedir(self, trabajo, exito, error)


def estado_vacio(master: Any, icon: str, titulo: str, detalle: str, boton: tuple[str, Callable[[], Any]] | None = None
                 ) -> Tarjeta:
    tarjeta = Tarjeta(master)
    tarjeta.grid_columnconfigure(0, weight=1)
    ctk.CTkLabel(tarjeta, text="", image=icono(icon, T.PRIMARY, 44)).grid(row=0, column=0, pady=(28, 8))
    Texto(tarjeta, titulo, 16, True, anchor="center").grid(row=1, column=0, sticky="ew", padx=20)
    Texto(tarjeta, detalle, 13, color=T.MUTED, anchor="center").grid(row=2, column=0, sticky="ew", padx=20,
                                                                     pady=(4, 8 if boton else 28))
    if boton:
        Boton(tarjeta, *boton).grid(row=3, column=0, pady=(6, 28))
    return tarjeta


class Dialogo(ctk.CTkToplevel):
    """Ventana emergente centrada, con contenido desplazable y botones siempre visibles."""

    def __init__(self, master: Any, titulo: str, ancho: int = 460, alto: int = 420) -> None:
        super().__init__(master, fg_color=T.BG)
        self.withdraw()
        self.title(f"Onclick · {titulo}")
        raiz = master.winfo_toplevel()
        escala = ctk.ScalingTracker.get_window_scaling(self)
        alto = min(alto, int((self.winfo_screenheight() - 90) / escala))
        x = raiz.winfo_rootx() + (raiz.winfo_width() - round(ancho * escala)) // 2
        y = raiz.winfo_rooty() + (raiz.winfo_height() - round(alto * escala)) // 2
        self.geometry(f"{ancho}x{alto}+{max(0, x)}+{max(0, y)}")
        self.minsize(min(340, ancho), min(260, alto))
        self.transient(raiz)
        self.grid_columnconfigure(0, weight=1)
        self.grid_rowconfigure(1, weight=1)
        cabecera = ctk.CTkFrame(self, fg_color=T.PRIMARY, corner_radius=0)
        cabecera.grid(row=0, column=0, sticky="ew")
        cabecera.grid_columnconfigure(0, weight=1)
        Texto(cabecera, titulo, 17, True, "#FFFFFF").grid(row=0, column=0, sticky="ew", padx=22, pady=14)
        self.cuerpo = Desplazable(self)
        self.cuerpo.grid(row=1, column=0, sticky="nsew", padx=(14, 4), pady=8)
        self.pie = ctk.CTkFrame(self, fg_color=T.SURFACE, corner_radius=0)
        self.pie.grid(row=2, column=0, sticky="ew")
        self.fila = 0
        self.aviso: Aviso | None = None
        self.bind("<Escape>", lambda _e: self.destroy())
        poner_icono(self)
        self.deiconify()
        self.after(120, self._enfocar)

    def _enfocar(self) -> None:
        self.lift()
        self.focus_force()
        self.grab_set()

    def poner(self, widget: Any, arriba: int = 6) -> Any:
        widget.grid(row=self.fila, column=0, sticky="ew", padx=8, pady=(arriba, 4))
        self.fila += 1
        return widget

    def boton(self, texto: str, comando: Callable[[], Any], estilo: str = "primario") -> Boton:
        boton = Boton(self.pie, texto, comando, estilo, height=40, width=110)
        boton.pack(side="right", padx=(0, 14), pady=12)
        return boton

    def error(self, mensaje: str) -> None:
        if self.aviso:
            self.aviso.destroy()
        self.aviso = Aviso(self.cuerpo, mensaje, "error")
        self.aviso.grid(row=99, column=0, sticky="ew", padx=8, pady=8)
        self.after(60, lambda: self.cuerpo._parent_canvas.yview_moveto(1))


def poner_icono(ventana: Any) -> None:
    ruta = ASSETS / "onclick.ico"

    def aplicar() -> None:
        try:
            ventana.iconbitmap(str(ruta))
        except tk.TclError:
            pass  # Fuera de Windows no se admite el formato .ico
    aplicar()
    # CustomTkinter pone su propio ícono a los 200 ms: se vuelve a aplicar el nuestro.
    ventana.after(260, aplicar)


def confirmar(master: Any, titulo: str, mensaje: str, accion: str, al_aceptar: Callable[[], Any],
              peligro: bool = False) -> Dialogo:
    dialogo = Dialogo(master, titulo, 440, 270)
    dialogo.poner(Texto(dialogo.cuerpo, mensaje, 13), 12)

    def aceptar() -> None:
        dialogo.destroy()
        al_aceptar()
    dialogo.boton(accion, aceptar, "peligro" if peligro else "primario")
    dialogo.boton("Volver", dialogo.destroy, "suave")
    return dialogo
