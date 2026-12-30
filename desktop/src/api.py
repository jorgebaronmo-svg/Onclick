"""Cliente de la API REST de Onclick (Laravel Sanctum + 2FA)."""
from __future__ import annotations

import threading
from typing import Any

import requests

from .config import API_URL, TIMEOUT


class ApiError(Exception):
    def __init__(self, message: str, status: int | None = None, data: dict[str, Any] | None = None) -> None:
        super().__init__(message)
        self.status = status
        self.data = data or {}


def _mensaje(response: requests.Response) -> tuple[str, dict[str, Any]]:
    try:
        body = response.json()
    except ValueError:
        body = {}
    if not isinstance(body, dict):
        body = {}
    if response.status_code == 429 and not body.get("retry_after_seconds"):
        return "Demasiados intentos seguidos. Espera un minuto y vuelve a intentarlo.", body
    if response.status_code >= 500:
        return "El servidor tuvo un problema. Intenta de nuevo en unos segundos.", body
    errores = body.get("errors")
    if isinstance(errores, dict) and errores:
        primero = next(iter(errores.values()))
        return str(primero[0] if isinstance(primero, list) and primero else primero), body
    return str(body.get("message") or f"Error HTTP {response.status_code}."), body


class ApiClient:
    """El token vive solo en memoria: al cerrar la aplicación se vuelve a pedir el código."""

    def __init__(self, base_url: str = API_URL) -> None:
        self.base_url = base_url.rstrip("/")
        self._token: str | None = None
        self._local = threading.local()

    @property
    def autenticado(self) -> bool:
        return self._token is not None

    def _session(self) -> requests.Session:
        if not hasattr(self._local, "session"):
            self._local.session = requests.Session()
        return self._local.session

    def _request(self, method: str, path: str, params: dict | None = None, body: dict | None = None) -> dict[str, Any]:
        headers = {"Accept": "application/json"}
        if self._token:
            headers["Authorization"] = f"Bearer {self._token}"
        # Solo las lecturas se reintentan: repetir un POST podría duplicar una reserva.
        intentos = 2 if method == "GET" else 1
        for intento in range(1, intentos + 1):
            try:
                response = self._session().request(
                    method, f"{self.base_url}/{path}", params=params, json=body, headers=headers, timeout=TIMEOUT)
                break
            except requests.Timeout as exc:
                if intento == intentos:
                    raise ApiError("El servidor está tardando en responder. Intenta de nuevo en 30 segundos.") from exc
            except requests.RequestException as exc:
                if intento == intentos:
                    raise ApiError("No pudimos conectar con Onclick. Revisa tu conexión a internet.") from exc
        if not response.ok:
            mensaje, data = _mensaje(response)
            raise ApiError(mensaje, response.status_code, data)
        try:
            data = response.json()
        except ValueError as exc:
            raise ApiError("El servidor devolvió una respuesta inesperada.") from exc
        return data if isinstance(data, dict) else {"data": data}

    # --- Sesión ---
    def health(self) -> dict[str, Any]:
        return self._request("GET", "health")

    def login(self, email: str, password: str) -> dict[str, Any]:
        return self._request("POST", "login", body={"email": email.strip().lower(), "password": password})

    def verify(self, email: str, code: str) -> dict[str, Any]:
        data = self._request("POST", "verify-2fa", body={
            "email": email, "code": code.strip(), "device_name": "onclick-escritorio"})
        if not data.get("token"):
            raise ApiError("El servidor no devolvió una sesión válida.")
        self._token = data["token"]
        return data["user"]

    def resend(self, email: str) -> dict[str, Any]:
        return self._request("POST", "verify-2fa/resend", body={"email": email})

    def register(self, datos: dict[str, Any]) -> dict[str, Any]:
        return self._request("POST", "register", body=datos)

    def forgot(self, email: str) -> dict[str, Any]:
        return self._request("POST", "forgot-password", body={"email": email.strip().lower()})

    def reset(self, email: str, code: str, password: str, confirmation: str) -> dict[str, Any]:
        return self._request("POST", "reset-password-code", body={
            "email": email.strip().lower(), "code": code.strip(),
            "password": password, "password_confirmation": confirmation})

    def logout(self) -> None:
        try:
            if self._token:
                self._request("POST", "logout")
        finally:
            self._token = None

    def olvidar_sesion(self) -> None:
        self._token = None

    # --- Catálogo ---
    def municipios(self) -> list[dict[str, Any]]:
        return self._request("GET", "municipios")["data"]

    def sedes(self, inactivas: bool = False) -> list[dict[str, Any]]:
        return self._request("GET", "centros-deportivos", {"include_inactive": 1} if inactivas else None)["data"]

    def canchas(self, inactivas: bool = False) -> list[dict[str, Any]]:
        return self._request("GET", "canchas", {"include_inactive": 1} if inactivas else None)["data"]

    def disponibilidad(self, cancha_id: int, fecha: str, duracion: int) -> dict[str, Any]:
        return self._request("GET", f"canchas/{cancha_id}/disponibilidad", {"fecha": fecha, "duracion": duracion})

    # --- Reservas ---
    def reservas(self) -> list[dict[str, Any]]:
        return self._request("GET", "reservas")["data"]

    def reservar(self, datos: dict[str, Any]) -> dict[str, Any]:
        return self._request("POST", "reservas", body=datos)

    def cancelar(self, reserva_id: int, motivo: str) -> dict[str, Any]:
        return self._request("PATCH", f"reservas/{reserva_id}/cancelar", body={"motivo": motivo})

    # --- Administración ---
    def stats(self) -> dict[str, Any]:
        return self._request("GET", "admin/dashboard/stats")["data"]

    def guardar(self, recurso: str, datos: dict[str, Any], registro_id: int | None = None) -> dict[str, Any]:
        """Crea o actualiza una sede («centros-deportivos») o una cancha («canchas»)."""
        if registro_id is None:
            return self._request("POST", f"admin/{recurso}", body=datos)
        return self._request("PUT", f"admin/{recurso}/{registro_id}", body=datos)

    def cambiar_estado(self, recurso: str, registro_id: int) -> dict[str, Any]:
        return self._request("PATCH", f"admin/{recurso}/{registro_id}/estado")

    def eliminar(self, recurso: str, registro_id: int) -> dict[str, Any]:
        return self._request("DELETE", f"admin/{recurso}/{registro_id}")

    def usuarios(self) -> list[dict[str, Any]]:
        return self._request("GET", "admin/usuarios")["data"]

    def cambiar_rol(self, usuario_id: int, rol: str) -> dict[str, Any]:
        return self._request("PATCH", f"admin/usuarios/{usuario_id}/rol", body={"role": rol})

    def cambiar_pago(self, pago_id: int, estado: str) -> dict[str, Any]:
        return self._request("PATCH", f"admin/pagos/{pago_id}", body={"estado_pago": estado})
