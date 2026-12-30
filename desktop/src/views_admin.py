"""Pantallas del panel administrativo."""
from __future__ import annotations

from typing import Any

import customtkinter as ctk

from . import theme as T
from .charts import Barras, ranking
from .config import cop, cop_corto, fecha_hora
from .images import icono
from .views_client import Listado, MisReservas, tarjeta_cancha, tarjeta_sede, vaciar
from .widgets import (Avatar, Boton, Buscador, Campo, Dato, Dialogo, Etiqueta, Fila, Filtros, Pagina, Rejilla, Tarjeta, Texto,
                      confirmar, estado_vacio)


class Dashboard(Pagina):
    titulo = "Dashboard administrativo"
    subtitulo = "Datos en tiempo real compartidos con la web y la aplicación Android"

    def construir(self) -> None:
        self.accion("Actualizar", self.refrescar, "borde", "refresh")
        self.zona = ctk.CTkFrame(self.cuerpo, fg_color="transparent")
        self.zona.grid(row=0, column=0, sticky="ew")
        self.zona.grid_columnconfigure(0, weight=1)
        self.datos: dict[str, Any] | None = None

    def refrescar(self) -> None:
        if self.datos is None:
            vaciar(self.zona)
            Texto(self.zona, "Cargando estadísticas…", 14, color=T.MUTED, anchor="center").grid(
                row=0, column=0, sticky="ew", pady=60)
        self.pedir(self.api.stats, self._pintar, self._fallo)

    def _fallo(self, exc: Exception) -> None:
        if self.datos is not None:
            self.app.notificar(str(exc), "error")
            return
        vaciar(self.zona)
        estado_vacio(self.zona, "alert", "No pudimos cargar las estadísticas", str(exc), ("Reintentar", self.refrescar)
                     ).grid(row=0, column=0, sticky="ew", padx=6)

    def _pintar(self, datos: dict[str, Any]) -> None:
        self.datos = datos
        vaciar(self.zona)
        k = datos["kpis"]
        mes = k["reservas_mes_desglose"]
        indicadores = Rejilla(self.zona, 210, 4)
        indicadores.grid(row=0, column=0, sticky="ew")
        for icon, titulo, valor, detalle in (
                ("card", "Ingresos del mes", cop(k["ingresos_mes_actual"]), f"Acumulado: {cop(k['ingresos_total_acumulado'])}"),
                ("calendar", "Reservas del mes", str(k["reservas_mes_actual"]),
                 f"{mes['confirmadas']} conf. · {mes['pendientes']} pend. · {mes['canceladas']} canc."),
                ("stadium", "Sedes / Canchas activas", f"{k['sedes_activas']} / {k['canchas_activas']}",
                 f"Total: {k['sedes_total']} sedes · {k['canchas_total']} canchas"),
                ("users", "Usuarios registrados", str(k["usuarios_total"]),
                 f"{k['pagos_pendientes']} pago(s) pend. · {k['reservas_hoy']} reserva(s) hoy")):
            tarjeta = indicadores.agregar(Tarjeta(indicadores))
            tarjeta.grid_columnconfigure(0, weight=1)
            Texto(tarjeta, titulo, 12, color=T.MUTED).grid(row=0, column=0, sticky="ew", padx=(16, 4), pady=(14, 0))
            ctk.CTkLabel(tarjeta, text="", image=icono(icon, T.PRIMARY, 20), width=36, height=36, corner_radius=10,
                         fg_color=T.PRIMARY_SOFT).grid(row=0, column=1, rowspan=2, sticky="ne", padx=(0, 14), pady=(14, 0))
            Texto(tarjeta, valor, 22, True, T.PRIMARY).grid(row=1, column=0, sticky="ew", padx=(16, 4))
            Texto(tarjeta, detalle, 11, color=T.MUTED).grid(row=2, column=0, columnspan=2, sticky="ew", padx=16, pady=(2, 14))
        graficos = Rejilla(self.zona, 400, 2)
        graficos.grid(row=1, column=0, sticky="ew")
        meses = [(m["label"], float(m["total"])) for m in datos["ingresos_por_mes"]]
        caja = self._caja(graficos, "Pagos confirmados (últimos 6 meses)", "Solo pagos con estado Pagado")
        self._grafico(caja, meses, "Aún no hay pagos confirmados en los últimos 6 meses.", cop_corto)
        dias = [(d["label"], d["reservas_count"]) for d in datos["demanda_por_dia"]]
        caja = self._caja(graficos, "Demanda por día de la semana", "Reservas válidas (excluye canceladas)")
        self._grafico(caja, dias, "Aún no hay reservas válidas para analizar por día.", lambda v: f"{v:.0f}", (4, 5, 6))
        unico = Rejilla(self.zona, 400, 1)
        unico.grid(row=2, column=0, sticky="ew", pady=(0, 12))
        caja = self._caja(unico, "Canchas más solicitadas (Top 8)", "Cantidad de reservas válidas por cancha")
        filas = [(c["nombre"], c["sede"], c["reservas_count"]) for c in datos["canchas_mas_solicitadas"]]
        contenido = ranking(caja, filas) if filas else Texto(caja, "Aún no hay reservas válidas.", 13, color=T.MUTED)
        contenido.grid(row=2, column=0, sticky="ew", padx=18, pady=(4, 8))

    @staticmethod
    def _caja(rejilla: Rejilla, titulo: str, detalle: str) -> Tarjeta:
        caja = rejilla.agregar(Tarjeta(rejilla))
        caja.grid_columnconfigure(0, weight=1)
        Texto(caja, titulo, 15, True).grid(row=0, column=0, sticky="ew", padx=18, pady=(14, 0))
        Texto(caja, detalle, 12, color=T.MUTED).grid(row=1, column=0, sticky="ew", padx=18, pady=(0, 8))
        return caja

    @staticmethod
    def _grafico(caja: Tarjeta, datos: list, vacio: str, formato: Any, resaltar: tuple = ()) -> None:
        if any(v for _, v in datos):
            Barras(caja, datos, formato, resaltar).grid(row=2, column=0, sticky="ew", padx=14, pady=(0, 14))
        else:
            Texto(caja, vacio, 13, color=T.MUTED, anchor="center").grid(row=2, column=0, sticky="ew", padx=18, pady=60)


class Catalogo(Listado):
    """Base común de sedes y canchas: buscar, crear, editar, activar y eliminar."""

    recurso = ""
    singular = ""
    minimo = 330
    formulario: Any = None

    def construir(self) -> None:
        super().construir()
        self.accion(f"Nueva {self.singular}", lambda: self.formulario(self, None), "primario", "plus")

    def filtros(self) -> None:
        self.texto = self.buscador("Nombre, ciudad o dirección")
        self.estado = Filtros(self.zona_filtros, [(None, "Todas"), (True, "Activas"), (False, "Inactivas")], self.reiniciar)
        self.estado.grid(row=1, column=0, sticky="ew")

    def visibles(self) -> list[dict[str, Any]]:
        busqueda = Buscador._simple(self.texto.valor())
        return [r for r in self.datos or [] if self.estado.actual in (None, r["activo"]) and busqueda in Buscador._simple(
            " ".join(str(r.get(c) or "") for c in ("nombre", "ciudad", "direccion", "sede")))]

    def pie(self, master: Any, registro: dict[str, Any]) -> Fila:
        acciones = Fila(master)
        acciones.agregar(Boton(acciones, "Editar", lambda: self.formulario(self, registro), "borde", "edit", 34, size=12))
        acciones.agregar(Boton(acciones, "Desactivar" if registro["activo"] else "Activar", lambda: self._estado(registro),
                               "suave", "power", 34, size=12))
        acciones.agregar(Boton(acciones, "Eliminar", lambda: self._eliminar(registro), "peligro", "trash", 34, size=12))
        return acciones

    def _hecho(self, data: dict[str, Any]) -> None:
        self.app.notificar(data["message"], "info" if data.get("action") == "deactivated" else "exito")
        self.refrescar()

    def _estado(self, registro: dict[str, Any]) -> None:
        verbo = "desactivar" if registro["activo"] else "activar"
        detalle = " Los clientes dejarán de verla y no podrán reservarla." if registro["activo"] else ""
        confirmar(self, f"{verbo.capitalize()} {self.singular}", f"¿Quieres {verbo} «{registro['nombre']}»?{detalle}",
                  verbo.capitalize(), lambda: self.pedir(
                      lambda: self.api.cambiar_estado(self.recurso, registro["id"]), self._hecho))

    def _eliminar(self, registro: dict[str, Any]) -> None:
        confirmar(self, f"Eliminar {self.singular}", f"¿Seguro que deseas eliminar «{registro['nombre']}»? Si tiene "
                  "registros asociados se desactivará, para conservar el historial de reservas y pagos.", "Eliminar",
                  lambda: self.pedir(lambda: self.api.eliminar(self.recurso, registro["id"]), self._hecho), peligro=True)


class Formulario(Dialogo):
    def __init__(self, pagina: Catalogo, registro: dict[str, Any] | None, alto: int) -> None:
        super().__init__(pagina, f"{'Editar' if registro else 'Nueva'} {pagina.singular}", 500, alto)
        self.pagina, self.registro = pagina, registro or {}
        self.campos()
        self.btn = self.boton("Guardar", self._guardar)
        self.boton("Cancelar", self.destroy, "suave")

    def campo(self, clave: str, titulo: str, ejemplo: str = "") -> Campo:
        valor = self.registro.get(clave)
        return self.poner(Campo(self.cuerpo, titulo, ejemplo, "" if valor is None else str(valor)))

    def campos(self) -> None:
        raise NotImplementedError

    def leer(self) -> dict[str, Any] | str:
        """Devuelve los datos listos para enviar, o el mensaje de lo que falta."""
        raise NotImplementedError

    def _guardar(self) -> None:
        datos = self.leer()
        if isinstance(datos, str):
            return self.error(datos)
        self.btn.ocupado("Guardando…")

        def listo(data: dict[str, Any]) -> None:
            self.destroy()
            self.pagina._hecho(data)

        def fallo(exc: Exception) -> None:
            self.btn.ocupado(None)
            self.error(str(exc))
        self.pagina.pedir(lambda: self.pagina.api.guardar(self.pagina.recurso, datos, self.registro.get("id")), listo, fallo)


class FormularioSede(Formulario):
    def __init__(self, pagina: Catalogo, registro: dict[str, Any] | None) -> None:
        super().__init__(pagina, registro, 700)
        pagina.app.con_municipios(self, lambda o: self.municipio.cargar(o, self.registro.get("municipio_id")),
                                  lambda exc: self.error(str(exc)))

    def campos(self) -> None:
        self.nombre = self.campo("nombre", "Nombre *")
        self.direccion = self.campo("direccion", "Dirección *")
        self.telefono = self.campo("telefono", "Teléfono *")
        self.numero = self.campo("numero_canchas", "Número de canchas *")
        self.municipio = self.poner(Buscador(self.cuerpo, "Municipio *"))
        self.poner(Texto(self.cuerpo, "¿Tiene parqueadero?", 12, True))
        self.parqueadero = self.poner(Filtros(self.cuerpo, [("si", "Sí"), ("no", "No")], lambda _v: None,
                                              self.registro.get("parqueadero") or "si"), 0)
        self.descripcion = self.campo("descripcion", "Descripción (opcional)")

    def leer(self) -> dict[str, Any] | str:
        datos = {"nombre": self.nombre.valor(), "direccion": self.direccion.valor(), "telefono": self.telefono.valor()}
        if not all(datos.values()):
            return "Completa el nombre, la dirección y el teléfono."
        if not self.numero.valor().isdigit() or int(self.numero.valor()) < 1:
            return "El número de canchas debe ser al menos 1."
        if self.municipio.elegido is None:
            return "Busca y selecciona el municipio en la lista."
        return {**datos, "numero_canchas": int(self.numero.valor()), "municipio_id": self.municipio.elegido,
                "parqueadero": self.parqueadero.actual, "descripcion": self.descripcion.valor() or None}


class FormularioCancha(Formulario):
    def __init__(self, pagina: Catalogo, registro: dict[str, Any] | None) -> None:
        super().__init__(pagina, registro, 540)
        pagina.pedir(lambda: pagina.api.sedes(True), self._sedes, lambda exc: self.error(str(exc)))

    def _sedes(self, sedes: list[dict[str, Any]]) -> None:
        if self.winfo_exists():
            self.sede.cargar([(s["id"], f"{s['nombre']} ({s['ciudad'] or 'Colombia'})") for s in sedes],
                             self.registro.get("centro_deportivo_id"))

    def campos(self) -> None:
        self.sede = self.poner(Buscador(self.cuerpo, "Sede *"))
        self.nombre = self.campo("nombre", "Nombre *", "Cancha 1 F5")
        self.precio = self.campo("precio", "Precio por hora (COP) *", "85000")
        self.descripcion = self.campo("descripcion", "Descripción (opcional)")

    def leer(self) -> dict[str, Any] | str:
        precio = self.precio.valor().replace(".", "").replace(",", "")
        if self.sede.elegido is None:
            return "Busca y selecciona la sede en la lista."
        if not self.nombre.valor():
            return "Escribe el nombre de la cancha."
        if not precio.isdigit() or int(precio) < 1000:
            return "El precio por hora debe ser de al menos $ 1.000."
        return {"centro_deportivo_id": self.sede.elegido, "nombre": self.nombre.valor(), "precio": int(precio),
                "descripcion": self.descripcion.valor() or None}


class Sedes(Catalogo):
    titulo = "Centros deportivos"
    subtitulo = "Crea, edita, activa o elimina sedes"
    recurso, singular, formulario = "centros-deportivos", "sede", FormularioSede
    vacio = ("stadium", "Sin sedes para mostrar", "Cambia el filtro o registra una sede nueva.")

    def consultar(self) -> Any:
        return self.api.sedes(True)

    def tarjeta(self, master: Any, sede: dict[str, Any]) -> Any:
        return tarjeta_sede(master, sede, lambda m: self.pie(m, sede), admin=True)


class Canchas(Catalogo):
    titulo = "Canchas"
    subtitulo = "Precios, descripción y mantenimiento de cada cancha"
    recurso, singular, formulario = "canchas", "cancha", FormularioCancha
    vacio = ("ball", "Sin canchas para mostrar", "Cambia el filtro o registra una cancha nueva.")

    def consultar(self) -> Any:
        return self.api.canchas(True)

    def tarjeta(self, master: Any, cancha: dict[str, Any]) -> Any:
        return tarjeta_cancha(master, cancha, lambda m: self.pie(m, cancha), admin=True)


class Reservas(MisReservas):
    titulo = "Reservas"
    subtitulo = "Todas las reservas de la web, el móvil y el escritorio"
    mostrar_cliente = True

    def construir(self) -> None:
        super().construir()
        self.accion("Nueva reserva", lambda: self.app.ir("inicio"), "primario", "plus")

    def filtros(self) -> None:
        super().filtros()
        self.texto = self.buscador("Código, cliente, cancha o sede")

    def visibles(self) -> list[dict[str, Any]]:
        busqueda = Buscador._simple(self.texto.valor())
        return [r for r in super().visibles() if busqueda in Buscador._simple(" ".join(str(r.get(c) or "") for c in (
            "codigo_comprobante", "nombre_cliente", "email_cliente", "cancha_nombre", "sede", "ciudad")))]


class Pagos(Listado):
    titulo = "Pagos"
    subtitulo = "Confirma pagos en sede y registra reembolsos"
    vacio = ("card", "Sin pagos para mostrar", "Los pagos aparecen al crear una reserva.")

    def filtros(self) -> None:
        self.texto = self.buscador("Comprobante, cliente o transacción")
        self.estado = Filtros(self.zona_filtros, [(None, "Todos"), ("Pendiente", "Pendientes"), ("Pagado", "Pagados"),
                                                  ("Reembolsado", "Reembolsados")], self.reiniciar)
        self.estado.grid(row=1, column=0, sticky="ew")
        self.total = Texto(self.zona_filtros, "", 14, True, T.PRIMARY)
        self.total.grid(row=2, column=0, sticky="ew", pady=(10, 0))

    def consultar(self) -> Any:
        return [r for r in self.api.reservas() if r["pago"]]

    def visibles(self) -> list[dict[str, Any]]:
        busqueda = Buscador._simple(self.texto.valor())
        return [r for r in self.datos or [] if self.estado.actual in (None, r["pago"]["estado_pago"])
                and busqueda in Buscador._simple(f"{r['codigo_comprobante']} {r['nombre_cliente']} "
                                                 f"{r['pago']['codigo_transaccion']}")]

    def pintar(self) -> None:
        recaudo = sum(r["pago"]["monto"] for r in self.datos or [] if r["pago"]["estado_pago"] == "Pagado")
        self.total.configure(text=f"Total recaudado: {cop(recaudo)}")
        super().pintar()

    def tarjeta(self, master: Any, reserva: dict[str, Any]) -> Any:
        pago = reserva["pago"]
        tarjeta = Tarjeta(master)
        tarjeta.grid_columnconfigure(0, weight=1)
        Texto(tarjeta, cop(pago["monto"]), 19, True, T.PRIMARY).grid(row=0, column=0, sticky="ew", padx=16, pady=(14, 2))
        Etiqueta(tarjeta, pago["estado_pago"]).grid(row=0, column=1, sticky="ne", padx=(0, 14), pady=(16, 0))
        for i, (icon, texto) in enumerate((
                ("receipt", reserva["codigo_comprobante"] or f"Reserva #{reserva['id']}"), ("user", reserva["nombre_cliente"]),
                ("card", " · ".join(x for x in (pago["metodo_pago"], pago["codigo_transaccion"]) if x)),
                ("clock", f"Pagado: {fecha_hora(pago['fecha_pago'])}" if pago["fecha_pago"] else "Sin fecha de pago"))):
            Dato(tarjeta, icon, texto).grid(row=1 + i, column=0, columnspan=2, sticky="ew", padx=16)
        tarjeta.grid_rowconfigure(6, weight=1)
        acciones = Fila(tarjeta)
        acciones.grid(row=7, column=0, columnspan=2, sticky="ew", padx=16, pady=(10, 14))
        if pago["estado_pago"] == "Pendiente" and reserva["estado"] != "cancelada":
            acciones.agregar(Boton(acciones, "Marcar pagado", lambda: self._cambiar(reserva, "pagado"), icon="check",
                                   height=34, size=12))
        if pago["estado_pago"] == "Pagado":
            acciones.agregar(Boton(acciones, "Reembolsar", lambda: self._cambiar(reserva, "reembolsado"), "peligro",
                                   "refresh", 34, size=12))
        return tarjeta

    def _cambiar(self, reserva: dict[str, Any], estado: str) -> None:
        def listo(data: dict[str, Any]) -> None:
            self.app.notificar(data["message"])
            self.refrescar()
        confirmar(self, "Actualizar pago", f"¿Marcar como {estado} el pago de {cop(reserva['pago']['monto'])} de "
                  f"{reserva['nombre_cliente']}?", "Confirmar",
                  lambda: self.pedir(lambda: self.api.cambiar_pago(reserva["pago"]["id"], estado), listo),
                  peligro=estado == "reembolsado")


class Usuarios(Listado):
    titulo = "Usuarios y roles"
    subtitulo = "Cuentas registradas en Onclick"
    vacio = ("users", "Sin usuarios para mostrar", "Cambia el filtro de búsqueda.")

    def filtros(self) -> None:
        self.texto = self.buscador("Nombre, correo o teléfono")
        self.rol = Filtros(self.zona_filtros, [(None, "Todos"), ("Administrador", "Administradores"), ("Usuario", "Usuarios")],
                           self.reiniciar)
        self.rol.grid(row=1, column=0, sticky="ew")

    def consultar(self) -> Any:
        return self.api.usuarios()

    def visibles(self) -> list[dict[str, Any]]:
        busqueda = Buscador._simple(self.texto.valor())
        return [u for u in self.datos or [] if self.rol.actual in (None, u["role"]) and busqueda in Buscador._simple(
            f"{u['name']} {u['apellido']} {u['email']} {u['telefono']}")]

    def tarjeta(self, master: Any, usuario: dict[str, Any]) -> Any:
        tarjeta = Tarjeta(master)
        tarjeta.grid_columnconfigure(1, weight=1)
        Avatar(tarjeta, usuario["name"], usuario["apellido"], 46).grid(row=0, column=0, rowspan=2, padx=(16, 12), pady=(16, 6), sticky="n")
        Texto(tarjeta, f"{usuario['name']} {usuario['apellido'] or ''}", 15, True).grid(
            row=0, column=1, sticky="ew", padx=(0, 16), pady=(14, 0))
        marcas = Fila(tarjeta)
        marcas.grid(row=1, column=1, sticky="ew", padx=(0, 16), pady=(2, 6))
        marcas.agregar(Etiqueta(marcas, usuario["role"]))
        marcas.agregar(Etiqueta(marcas, "Activa" if usuario["activo"] else "Inactiva"))
        Dato(tarjeta, "mail", usuario["email"]).grid(row=2, column=0, columnspan=2, sticky="ew", padx=16)
        Dato(tarjeta, "phone", usuario["telefono"] or "Sin teléfono").grid(row=3, column=0, columnspan=2, sticky="ew", padx=16)
        if usuario["id"] == self.app.usuario.get("id"):
            Texto(tarjeta, "Esta es tu cuenta", 12, color=T.MUTED).grid(row=4, column=0, columnspan=2, sticky="ew", padx=16,
                                                                        pady=(8, 16))
        else:
            nuevo = "Usuario" if usuario["role"] == "Administrador" else "Administrador"
            Boton(tarjeta, f"Cambiar a {nuevo}", lambda: self._cambiar(usuario, nuevo), "borde", "users", 34, size=12).grid(
                row=4, column=0, columnspan=2, sticky="w", padx=16, pady=(10, 16))
        return tarjeta

    def _cambiar(self, usuario: dict[str, Any], rol: str) -> None:
        def listo(data: dict[str, Any]) -> None:
            self.app.notificar(data["message"])
            self.refrescar()
        confirmar(self, "Cambiar rol", f"¿Cambiar el rol de {usuario['name']} {usuario['apellido'] or ''} a {rol}?", "Cambiar rol",
                  lambda: self.pedir(lambda: self.api.cambiar_rol(usuario["id"], rol), listo))
