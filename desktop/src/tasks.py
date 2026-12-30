"""Ejecuta las peticiones en segundo plano para que la ventana nunca se congele."""
from __future__ import annotations

import queue
from concurrent.futures import ThreadPoolExecutor
from typing import Any, Callable

_pool = ThreadPoolExecutor(max_workers=6, thread_name_prefix="onclick")
_listos: queue.Queue = queue.Queue()


def iniciar(root: Any) -> None:
    """Entrega los resultados en el hilo de la interfaz (Tk no admite otros hilos)."""
    def revisar() -> None:
        for _ in range(12):
            try:
                duenio, funcion, valor = _listos.get_nowait()
            except queue.Empty:
                break
            if duenio.winfo_exists():
                funcion(valor)
        root.after(30, revisar)
    revisar()


def ejecutar(duenio: Any, trabajo: Callable[[], Any], exito: Callable[[Any], None],
             error: Callable[[Exception], None] | None = None) -> None:
    def correr() -> None:
        try:
            _listos.put((duenio, exito, trabajo()))
        except Exception as exc:  # el error se muestra en la interfaz
            if error:
                _listos.put((duenio, error, exc))
    _pool.submit(correr)
