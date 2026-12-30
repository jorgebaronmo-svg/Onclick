"""Gráficos de barras que se redibujan al tamaño disponible."""
from __future__ import annotations

import math
import tkinter as tk
from typing import Any, Callable, Sequence

import customtkinter as ctk
from PIL import Image, ImageDraw, ImageTk

from . import theme as T
from .widgets import Texto


def escala_eje(maximo: float) -> tuple[float, float]:
    """Tope y paso «redondos» del eje (1, 2 o 5 por una potencia de 10), con pasos enteros."""
    if maximo <= 0:
        return 4, 1
    base = 10 ** math.floor(math.log10(maximo / 4))
    paso = next(m * base for m in (1, 2, 5, 10) if m * base * 4 >= maximo)
    paso = max(1, paso)
    return math.ceil(maximo / paso) * paso, paso


class Barras(tk.Canvas):
    """Barras verticales con eje, cuadrícula y valores."""

    def __init__(self, master: Any, datos: Sequence[tuple[str, float]], formato: Callable[[float], str] = str,
                 resaltar: Sequence[int] = (), alto: int = 240) -> None:
        self.escala = ctk.ScalingTracker.get_widget_scaling(master)
        super().__init__(master, bg=T.SURFACE, highlightthickness=0, height=round(alto * self.escala), width=1)
        self.datos, self.formato, self.resaltar = list(datos), formato, set(resaltar)
        self._espera: str | None = None
        self.bind("<Configure>", self._cambio)

    def _cambio(self, _evento: Any) -> None:
        if self._espera:
            self.after_cancel(self._espera)
        self._espera = self.after(50, self._dibujar)

    def _fuente(self, size: int, bold: bool = False) -> tuple[str, int, str]:
        return T.FAMILY, -round(size * self.escala), "bold" if bold else "normal"

    def _dibujar(self) -> None:
        self._espera = None
        ancho, alto, e = self.winfo_width(), self.winfo_height(), self.escala
        if ancho < 60 or not self.datos:
            return
        self.delete("all")
        tope, paso = escala_eje(max(v for _, v in self.datos))
        marcas = [i * paso for i in range(round(tope / paso) + 1)]
        etiquetas = [self.create_text(0, 0, text=self.formato(m), font=self._fuente(11)) for m in marcas]
        izquierda = max(self.bbox(i)[2] - self.bbox(i)[0] for i in etiquetas) + round(12 * e)
        self.delete("all")
        arriba, abajo, derecha = round(22 * e), alto - round(28 * e), ancho - round(6 * e)
        def y(valor: float) -> float:
            return abajo - (abajo - arriba) * valor / tope
        # Las barras se dibujan al triple y se reducen para suavizar los bordes.
        k = 3
        lienzo = Image.new("RGB", (ancho * k, alto * k), T.SURFACE)
        dibujo = ImageDraw.Draw(lienzo)
        for marca in marcas:
            dibujo.line((izquierda * k, y(marca) * k, derecha * k, y(marca) * k),
                        fill=T.OUTLINE if marca == 0 else T.SURFACE_ALT, width=k)
        espacio = (derecha - izquierda) / len(self.datos)
        grosor = min(espacio * 0.62, 56 * e)
        centros = [izquierda + espacio * (i + 0.5) for i in range(len(self.datos))]
        for i, (centro, (_, valor)) in enumerate(zip(centros, self.datos)):
            if valor > 0:
                radio = min(6 * e, abajo - y(valor)) * k
                dibujo.rounded_rectangle(((centro - grosor / 2) * k, y(valor) * k, (centro + grosor / 2) * k, abajo * k),
                                         radio, fill=T.ACCENT if i in self.resaltar else T.PRIMARY,
                                         corners=(True, True, False, False))
        self._imagen = ImageTk.PhotoImage(lienzo.resize((ancho, alto), Image.Resampling.LANCZOS))
        self.create_image(0, 0, image=self._imagen, anchor="nw")
        for marca in marcas:
            self.create_text(izquierda - 7 * e, y(marca), text=self.formato(marca), anchor="e", fill=T.MUTED,
                             font=self._fuente(11))
        for centro, (nombre, valor) in zip(centros, self.datos):
            self.create_text(centro, abajo + 14 * e, text=nombre, fill=T.TEXT, font=self._fuente(12))
            if valor > 0:
                self.create_text(centro, y(valor) - 9 * e, text=self.formato(valor), fill=T.TEXT,
                                 font=self._fuente(11, True))


def ranking(master: Any, filas: Sequence[tuple[str, str, int]]) -> ctk.CTkFrame:
    """Lista con barra de progreso: el nombre completo va arriba y nunca queda tapado."""
    marco = ctk.CTkFrame(master, fg_color="transparent")
    marco.grid_columnconfigure(0, weight=1)
    maximo = max((cantidad for *_, cantidad in filas), default=1) or 1
    for i, (nombre, sede, cantidad) in enumerate(filas):
        Texto(marco, nombre, 13, True).grid(row=i * 3, column=0, sticky="ew")
        ctk.CTkLabel(marco, text=f"{cantidad} res.", font=T.font(12, True), text_color=T.PRIMARY,
                     height=20).grid(row=i * 3, column=1, sticky="ne", padx=(10, 0))
        Texto(marco, sede, 11, color=T.MUTED).grid(row=i * 3 + 1, column=0, columnspan=2, sticky="ew")
        barra = ctk.CTkProgressBar(marco, height=10, corner_radius=5, fg_color=T.PRIMARY_SOFT,
                                   progress_color=T.PRIMARY, border_width=0)
        barra.set(cantidad / maximo)
        barra.grid(row=i * 3 + 2, column=0, columnspan=2, sticky="ew", pady=(4, 12))
    return marco
