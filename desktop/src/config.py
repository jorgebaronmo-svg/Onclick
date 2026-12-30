"""Rutas, dirección de la API y formatos de fecha y dinero."""
from __future__ import annotations

import os
import sys
from datetime import date, datetime, timedelta, timezone
from pathlib import Path

API_URL = os.environ.get("ONCLICK_API_URL", "https://onclick-0ffw.onrender.com/api").rstrip("/")
# Render (plan gratuito) puede tardar hasta 45 s en despertar.
TIMEOUT = (20, 60)

BASE_DIR = Path(getattr(sys, "_MEIPASS", Path(__file__).resolve().parent.parent))
ASSETS = BASE_DIR / "assets"
CACHE_DIR = Path(os.environ.get("LOCALAPPDATA") or Path.home() / ".cache") / "Onclick" / "imagenes"

BOGOTA = timezone(timedelta(hours=-5))
DIAS = ("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
MESES = ("Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto",
         "Septiembre", "Octubre", "Noviembre", "Diciembre")


def hoy() -> date:
    return datetime.now(BOGOTA).date()


def cop(valor: float | int | None) -> str:
    return "$ " + f"{int(round(float(valor or 0))):,}".replace(",", ".")


def cop_corto(valor: float) -> str:
    if valor >= 1_000_000:
        return f"$ {valor / 1_000_000:.1f}".replace(".", ",").replace(",0", "") + " M"
    if valor >= 1_000:
        return f"$ {valor / 1_000:.0f} k"
    return f"$ {valor:.0f}"


def fecha_larga(dia: date) -> str:
    return f"{DIAS[dia.weekday()]} {dia.day} de {MESES[dia.month - 1].lower()} de {dia.year}"


def fecha_hora(iso: str | None) -> str:
    """Convierte la fecha ISO de la API en «31 dic 2026 · 14:00» (hora de Colombia)."""
    if not iso:
        return "—"
    try:
        momento = datetime.fromisoformat(iso.replace("Z", "+00:00"))
    except ValueError:
        return iso[:16].replace("T", " ")
    if momento.tzinfo:
        momento = momento.astimezone(BOGOTA)
    return f"{momento.day} {MESES[momento.month - 1][:3].lower()} {momento.year} · {momento:%H:%M}"
