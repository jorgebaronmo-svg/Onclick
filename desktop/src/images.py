"""Íconos y fotos: descarga, caché en disco y recorte con esquinas redondeadas."""
from __future__ import annotations

import hashlib
import io
import tkinter as tk
from functools import lru_cache
from typing import Any
from urllib.parse import quote, urlsplit, urlunsplit

import customtkinter as ctk
import requests
from PIL import Image, ImageDraw, ImageOps, ImageTk

from . import tasks, theme as T
from .config import ASSETS, CACHE_DIR, TIMEOUT

MAX_BYTES = 15 * 1024 * 1024
_fotos: dict[str, Image.Image] = {}


@lru_cache(maxsize=256)
def _tinte(nombre: str, color: str) -> Image.Image:
    alfa = Image.open(ASSETS / "icons" / f"{nombre}.png").convert("RGBA").getchannel("A")
    imagen = Image.new("RGBA", alfa.size, color)
    imagen.putalpha(alfa)
    return imagen


@lru_cache(maxsize=256)
def icono(nombre: str, color: str = T.PRIMARY, size: int = 18) -> ctk.CTkImage:
    return ctk.CTkImage(_tinte(nombre, color), size=(size, size))


@lru_cache(maxsize=4)
def logo(size: int) -> ctk.CTkImage:
    original = Image.open(ASSETS / "logo_sinfondo.png").convert("RGBA")
    original = original.crop(original.getbbox())
    alto = round(size * original.height / original.width)
    return ctk.CTkImage(original, size=(size, alto))


def descargar(url: str) -> Image.Image:
    """Devuelve la foto desde memoria, disco o internet, en ese orden."""
    if url in _fotos:
        return _fotos[url]
    ruta = CACHE_DIR / (hashlib.sha256(url.encode()).hexdigest() + ".jpg")
    if ruta.exists():
        foto = Image.open(ruta).convert("RGB")
    else:
        partes = urlsplit(url)
        # Algunos archivos tienen espacios en el nombre («monumenta 1.jpg»).
        limpia = urlunsplit(partes._replace(path=quote(partes.path, safe="/%")))
        respuesta = requests.get(limpia, timeout=TIMEOUT)
        respuesta.raise_for_status()
        if len(respuesta.content) > MAX_BYTES:
            raise ValueError("Imagen demasiado grande")
        original = Image.open(io.BytesIO(respuesta.content))
        original = ImageOps.exif_transpose(original).convert("RGBA")
        original.thumbnail((1100, 1100))
        foto = Image.new("RGB", original.size, T.PRIMARY_SOFT)
        foto.paste(original, mask=original.getchannel("A"))
        CACHE_DIR.mkdir(parents=True, exist_ok=True)
        foto.save(ruta, quality=88)
    _fotos[url] = foto
    return foto


def recortar(foto: Image.Image, ancho: int, alto: int, radio: int, fondo: str) -> Image.Image:
    """Llena el rectángulo sin deformar la foto y redondea las esquinas."""
    ajustada = ImageOps.fit(foto, (ancho, alto), Image.Resampling.LANCZOS)
    mascara = Image.new("L", (ancho * 3, alto * 3), 0)
    ImageDraw.Draw(mascara).rounded_rectangle((0, 0, ancho * 3 - 1, alto * 3 - 1), radio * 3, fill=255)
    lienzo = Image.new("RGB", (ancho, alto), fondo)
    lienzo.paste(ajustada, mask=mascara.resize((ancho, alto), Image.Resampling.LANCZOS))
    return lienzo


class Foto(tk.Label):
    """Foto remota que se adapta al ancho disponible; muestra un ícono si no hay imagen."""

    def __init__(self, master: Any, url: str | None, alto: int = 150, icono_vacio: str = "stadium",
                 fondo: str = T.SURFACE) -> None:
        self.escala = ctk.ScalingTracker.get_widget_scaling(master)
        self.alto = round(alto * self.escala)
        self.fondo = fondo
        self.icono_vacio = icono_vacio
        self.foto: Image.Image | None = None
        self.ancho = 0
        self._espera: str | None = None
        self._vacia = tk.PhotoImage(width=1, height=self.alto)
        super().__init__(master, image=self._vacia, bg=fondo, bd=0, height=self.alto, width=1)
        self.bind("<Configure>", self._cambio, add="+")
        if url:
            tasks.ejecutar(self, lambda: descargar(url), self._lista, lambda _exc: None)

    def _lista(self, foto: Image.Image) -> None:
        self.foto = foto
        self._dibujar()

    def _cambio(self, evento: Any) -> None:
        if abs(evento.width - self.ancho) < 2:
            return
        self.ancho = evento.width
        if self._espera:
            self.after_cancel(self._espera)
        self._espera = self.after(60, self._dibujar)

    def _dibujar(self) -> None:
        self._espera = None
        if self.ancho < 20:
            return
        radio = round(12 * self.escala)
        if self.foto:
            imagen = recortar(self.foto, self.ancho, self.alto, radio, self.fondo)
        else:
            imagen = recortar(Image.new("RGB", (8, 8), T.PRIMARY_SOFT), self.ancho, self.alto, radio, self.fondo)
            lado = min(self.alto // 2, round(56 * self.escala))
            marca = _tinte(self.icono_vacio, T.PRIMARY).resize((lado, lado), Image.Resampling.LANCZOS)
            imagen.paste(marca, ((self.ancho - lado) // 2, (self.alto - lado) // 2), marca)
        self._imagen = ImageTk.PhotoImage(imagen)
        self.configure(image=self._imagen)
