<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link rel="shortcut icon" href="{{ asset('img/logo_sinfondo.png') }}">
    <link href="{{ asset('css/bootstrap.min.css') }}" rel="stylesheet">
    <link href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.0.0-beta3/css/all.min.css" rel="stylesheet">
    <link href="{{ asset('css/tiny-slider.css') }}" rel="stylesheet">
    <link href="{{ asset('css/style.css') }}" rel="stylesheet">
    <title>Onclick | Mis Reservas y Comprobantes</title>
</head>
<body class="bg-light">
    @include('partials.navbar-client')

    <div class="container my-5 reservas-page-container">
        <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-2">
            <h1 class="h2 text-success mb-0">Mis Reservas y Comprobantes</h1>
            <a href="{{ route('listaCentrosDeportivosuser') }}" class="btn btn-primary btn-sm">Nueva Reserva</a>
        </div>

        @if (session('success'))
            <div class="alert alert-success">{{ session('success') }}</div>
        @endif
        @if (session('warning'))
            <div class="alert alert-warning">{{ session('warning') }}</div>
        @endif
        @if (isset($errors) && $errors->any())
            <div class="alert alert-danger">
                <ul class="mb-0">
                    @foreach ($errors->all() as $error)
                        <li>{{ $error }}</li>
                    @endforeach
                </ul>
            </div>
        @endif

        <div class="card shadow-sm d-none d-md-block">
            <div class="card-body table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead>
                        <tr>
                            <th>Código</th>
                            <th>Sede / Cancha</th>
                            <th>Fecha y Hora</th>
                            <th>Duración</th>
                            <th>Total</th>
                            <th>Estado Reserva</th>
                            <th>Pago</th>
                            <th class="text-end">Acciones</th>
                        </tr>
                    </thead>
                    <tbody>
                        @forelse ($reservas as $reserva)
                            @php($estadoPago = $reserva->pago?->estado ?? ucfirst($reserva->factura?->estado_pago ?? $reserva->factura?->estadodepago ?? 'Pendiente'))
                            @php($metodoPago = $reserva->pago?->metodo_pago ?? ucfirst($reserva->factura?->metodo_pago ?? 'Efectivo'))
                            @php($pagoPendiente = strtolower($estadoPago) === 'pendiente' && $reserva->estado !== 'cancelada')
                            <tr>
                                <td>
                                    <strong>{{ $reserva->codigo_comprobante ?? '#'.$reserva->id }}</strong>
                                    @if ($reserva->pago?->codigo_transaccion)
                                        <br><small class="text-muted">{{ $reserva->pago->codigo_transaccion }}</small>
                                    @endif
                                </td>
                                <td>
                                    {{ $reserva->cancha?->centroDeportivo?->nombre ?? '-' }}<br>
                                    <small class="text-muted">{{ $reserva->cancha?->nombre ?? 'Cancha no asignada' }}</small>
                                </td>
                                <td>{{ optional($reserva->fecha_reserva)->format('d/m/Y H:i') }}</td>
                                <td>{{ $reserva->duracion }} hora(s)</td>
                                <td>$ {{ number_format((float) $reserva->total_precio, 0, ',', '.') }}</td>
                                <td>
                                    <span class="badge bg-{{ $reserva->estado === 'cancelada' ? 'danger' : 'success' }}">
                                        {{ ucfirst($reserva->estado) }}
                                    </span>
                                </td>
                                <td>
                                    <span class="badge bg-{{ strtolower($estadoPago) === 'pagado' ? 'success' : (strtolower($estadoPago) === 'reembolsado' ? 'info' : 'warning text-dark') }}">
                                        {{ $estadoPago }}
                                    </span>
                                    <br><small class="text-muted">{{ $metodoPago }}</small>
                                </td>
                                <td class="text-end">
                                    <div class="d-inline-flex flex-wrap justify-content-end gap-1">
                                        @if ($pagoPendiente)
                                            <button
                                                type="button"
                                                class="btn btn-success btn-sm js-pay-now-btn"
                                                data-reserva-id="{{ $reserva->id }}"
                                                data-codigo="{{ $reserva->codigo_comprobante ?? '#'.$reserva->id }}"
                                                data-monto="$ {{ number_format((float) $reserva->total_precio, 0, ',', '.') }}"
                                            >
                                                Pagar Ahora
                                            </button>
                                        @endif

                                        <a href="{{ route('reservas.comprobante', $reserva->id) }}" class="btn btn-outline-primary btn-sm">
                                            Comprobante
                                        </a>

                                        @if ($reserva->estado !== 'cancelada')
                                            <form action="{{ route('reservas.cancelar', $reserva->id) }}" method="POST" class="d-inline" onsubmit="return askCancelMotivo(this);">
                                                @csrf
                                                @method('PATCH')
                                                <input type="hidden" name="motivo_cancelacion" value="">
                                                <button type="submit" class="btn btn-outline-danger btn-sm">Cancelar</button>
                                            </form>
                                        @endif
                                    </div>
                                </td>
                            </tr>
                        @empty
                            <tr>
                                <td colspan="8" class="text-center text-muted py-4">Aún no has realizado reservas.</td>
                            </tr>
                        @endforelse
                    </tbody>
                </table>
            </div>
        </div>

        <!-- Tarjetas apiladas para móvil (< 768px) -->
        <div class="d-md-none">
            @forelse ($reservas as $reserva)
                @php($estadoPago = $reserva->pago?->estado ?? ucfirst($reserva->factura?->estado_pago ?? $reserva->factura?->estadodepago ?? 'Pendiente'))
                @php($metodoPago = $reserva->pago?->metodo_pago ?? ucfirst($reserva->factura?->metodo_pago ?? 'Efectivo'))
                @php($pagoPendiente = strtolower($estadoPago) === 'pendiente' && $reserva->estado !== 'cancelada')
                <div class="card shadow-sm mb-3">
                    <div class="card-body">
                        <div class="d-flex justify-content-between align-items-start mb-2">
                            <div>
                                <strong class="d-block">{{ $reserva->codigo_comprobante ?? '#'.$reserva->id }}</strong>
                                @if ($reserva->pago?->codigo_transaccion)
                                    <small class="text-muted">{{ $reserva->pago->codigo_transaccion }}</small>
                                @endif
                            </div>
                            <span class="badge bg-{{ $reserva->estado === 'cancelada' ? 'danger' : 'success' }}">
                                {{ ucfirst($reserva->estado) }}
                            </span>
                        </div>

                        <p class="small mb-2">
                            <strong>Sede:</strong> {{ $reserva->cancha?->centroDeportivo?->nombre ?? '-' }}<br>
                            <strong>Cancha:</strong> {{ $reserva->cancha?->nombre ?? 'Cancha no asignada' }}<br>
                            <strong>Fecha:</strong> {{ optional($reserva->fecha_reserva)->format('d/m/Y H:i') }} ({{ $reserva->duracion }}h)<br>
                            <strong>Total:</strong> $ {{ number_format((float) $reserva->total_precio, 0, ',', '.') }}<br>
                            <strong>Pago:</strong>
                            <span class="badge bg-{{ strtolower($estadoPago) === 'pagado' ? 'success' : (strtolower($estadoPago) === 'reembolsado' ? 'info' : 'warning text-dark') }}">
                                {{ $estadoPago }}
                            </span>
                            ({{ $metodoPago }})
                        </p>

                        <div class="d-grid gap-2">
                            @if ($pagoPendiente)
                                <button
                                    type="button"
                                    class="btn btn-success btn-sm js-pay-now-btn"
                                    data-reserva-id="{{ $reserva->id }}"
                                    data-codigo="{{ $reserva->codigo_comprobante ?? '#'.$reserva->id }}"
                                    data-monto="$ {{ number_format((float) $reserva->total_precio, 0, ',', '.') }}"
                                >
                                    Pagar Ahora
                                </button>
                            @endif

                            <a href="{{ route('reservas.comprobante', $reserva->id) }}" class="btn btn-outline-primary btn-sm">
                                Ver Comprobante
                            </a>

                            @if ($reserva->estado !== 'cancelada')
                                <form action="{{ route('reservas.cancelar', $reserva->id) }}" method="POST" onsubmit="return askCancelMotivo(this);">
                                    @csrf
                                    @method('PATCH')
                                    <input type="hidden" name="motivo_cancelacion" value="">
                                    <button type="submit" class="btn btn-outline-danger btn-sm w-100">Cancelar Reserva</button>
                                </form>
                            @endif
                        </div>
                    </div>
                </div>
            @empty
                <div class="card shadow-sm">
                    <div class="card-body text-center text-muted py-4">Aún no has realizado reservas.</div>
                </div>
            @endforelse
        </div>
    </div>

    <!-- Modal Simular Pago Posterior -->
    <div class="modal fade" id="payNowModal" tabindex="-1" aria-labelledby="payNowModalLabel" aria-hidden="true">
        <div class="modal-dialog modal-dialog-scrollable modal-dialog-centered">
            <form method="POST" id="payNowForm" action="" class="modal-content">
                @csrf
                    <div class="modal-header bg-success text-white">
                        <h2 class="modal-title h5 mb-0" id="payNowModalLabel">Simular Pago de Reserva</h2>
                        <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Cerrar"></button>
                    </div>
                    <div class="modal-body">
                        <p class="small mb-3">
                            Reserva: <strong id="payModalCodigo"></strong> &middot;
                            Total a pagar: <strong class="text-success" id="payModalMonto"></strong>
                        </p>
                        <div class="mb-3">
                            <label for="pay_metodo_pago" class="form-label small fw-semibold">Método de Pago Digital</label>
                            <select name="metodo_pago" id="pay_metodo_pago" class="form-select" required>
                                <option value="Nequi">Nequi</option>
                                <option value="Daviplata">Daviplata</option>
                                <option value="PSE">PSE</option>
                                <option value="Tarjeta">Tarjeta Crédito / Débito</option>
                            </select>
                        </div>
                        <div class="mb-2">
                            <label for="pay_referencia_pago" class="form-label small fw-semibold" id="payRefLabel">Número celular o referencia</label>
                            <input type="text" name="referencia_pago" id="pay_referencia_pago" class="form-control" placeholder="Ej. 3001234567" required>
                        </div>
                    </div>
                    <div class="modal-footer">
                        <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Cerrar</button>
                        <button type="submit" class="btn btn-success">Simular Pago Ahora</button>
                    </div>
            </form>
        </div>
    </div>

    @include('partials.footer-onclick')

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
    <script>
        function askCancelMotivo(form) {
            const motivo = window.prompt('Indica el motivo de la cancelación (mínimo 5 caracteres):');
            if (!motivo || motivo.trim().length < 5) {
                return false;
            }
            form.querySelector('input[name="motivo_cancelacion"]').value = motivo.trim();
            return true;
        }

        document.addEventListener('DOMContentLoaded', function () {
            const modalEl = document.getElementById('payNowModal');
            if (!modalEl) return;
            const payModal = new bootstrap.Modal(modalEl);
            const payForm = document.getElementById('payNowForm');
            const payCodigo = document.getElementById('payModalCodigo');
            const payMonto = document.getElementById('payModalMonto');

            document.querySelectorAll('.js-pay-now-btn').forEach(function (button) {
                button.addEventListener('click', function () {
                    const id = button.getAttribute('data-reserva-id');
                    payForm.action = '/reservas/' + encodeURIComponent(id) + '/simular-pago';
                    payCodigo.textContent = button.getAttribute('data-codigo');
                    payMonto.textContent = button.getAttribute('data-monto');
                    payModal.show();
                });
            });
        });
    </script>
</body>
</html>
