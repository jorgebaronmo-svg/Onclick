"""Paleta y tipografía oficiales: las mismas de la web y de la aplicación Android."""
from __future__ import annotations

import customtkinter as ctk

PRIMARY = "#3B5D50"
PRIMARY_DARK = "#284037"
PRIMARY_HOVER = "#314D43"
PRIMARY_SOFT = "#DCE8E3"
ACCENT = "#F9BF29"
ACCENT_SOFT = "#FFF1C7"
BG = "#F4F6F5"
SURFACE = "#FFFFFF"
SURFACE_ALT = "#EBF0EE"
OUTLINE = "#CFD9D5"
TEXT = "#1F2925"
MUTED = "#5C6B65"
ERROR = "#B3261E"
ERROR_SOFT = "#FDECEA"
SUCCESS = "#1B5E20"
SUCCESS_SOFT = "#E8F5E9"
WARNING = "#9A5B00"
WARNING_SOFT = "#FFF4DE"
NEUTRAL_SOFT = "#ECEFF1"

FAMILY = "Segoe UI"

_ESTADOS = {
    "confirmada": (SUCCESS_SOFT, SUCCESS), "pagado": (SUCCESS_SOFT, SUCCESS), "activa": (SUCCESS_SOFT, SUCCESS),
    "finalizada": (PRIMARY_SOFT, PRIMARY), "administrador": (ACCENT_SOFT, WARNING), "usuario": (PRIMARY_SOFT, PRIMARY),
    "pendiente": (WARNING_SOFT, WARNING), "mantenimiento": (WARNING_SOFT, WARNING),
    "cancelada": (ERROR_SOFT, ERROR), "reembolsado": (NEUTRAL_SOFT, MUTED), "inactiva": (NEUTRAL_SOFT, MUTED),
}


def font(size: int = 14, bold: bool = False) -> tuple[str, int, str]:
    return FAMILY, size, "bold" if bold else "normal"


def estado(valor: str) -> tuple[str, str]:
    return _ESTADOS.get(valor.lower(), (NEUTRAL_SOFT, MUTED))


def configurar() -> None:
    ctk.set_appearance_mode("light")
