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
    <link href="https://cdn.jsdelivr.net/npm/fullcalendar@5.10.2/main.min.css" rel="stylesheet">
    <title>Onclick | Reservar {{ $cancha->nombre }}</title>
</head>
<body class="bg-light">
    @include('partials.navbar-client')

    <div class="container my-5 reservas-page-container">
        <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-2">
            <div>
                <h1 class="h2 text-success mb-1">Reservar: <span id="headerCanchaNombre">{{ $cancha->nombre }}</span></h1>
                <p class="text-muted mb-0" id="headerSedeNombre">
                    {{ $cancha->centroDeportivo?->nombre }} &middot; {{ $cancha->centroDeportivo?->municipio?->nombre }}
                </p>
            </div>
            <div class="d-flex gap-2">
                <a href="{{ route('listaCentrosDeportivosuser') }}" class="btn btn-outline-secondary btn-sm">Cambiar Sede</a>
                <a href="{{ route('Reservas.listar') }}" class="btn btn-outline-primary btn-sm">Ver Mis Reservas</a>
            </div>
        </div>

        @if (session('booking_conflict'))
            @php($conflict = session('booking_conflict'))
            <div class="alert alert-warning">
                <strong>No se pudo completar la reserva:</strong> {{ $conflict['message'] }}
                @if (!empty($conflict['available_slots']))
                    <div class="mt-2">
                        <span class="fw-semibold">Horarios exactos disponibles para ese día:</span>
                        <div class="d-flex flex-wrap gap-2 mt-2">
                            @foreach ($conflict['available_slots'] as $slot)
                                <button type="button" class="btn btn-sm btn-outline-success js-open-slot-modal" data-hour="{{ $slot['hora_inicio'] }}">
                                    {{ $slot['hora_inicio'] }} - {{ $slot['hora_fin'] }}
                                </button>
                            @endforeach
                        </div>
                    </div>
                @endif
            </div>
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

        <div class="card mb-4 shadow-sm">
            <div class="card-body row g-3 align-items-center">
                <div class="col-md-5">
                    <label for="canchaSelector" class="form-label fw-semibold mb-1">Cancha seleccionada</label>
                    <select class="form-select" id="canchaSelector">
                        @foreach ($canchas as $item)
                            <option
                                value="{{ $item->id }}"
                                data-nombre="{{ $item->nombre }}"
                                data-sede="{{ $item->centroDeportivo?->nombre ?? 'Sede Onclick' }}"
                                data-ciudad="{{ $item->centroDeportivo?->municipio?->nombre ?? '' }}"
                                data-precio="{{ $item->precio }}"
                                {{ $cancha->id == $item->id ? 'selected' : '' }}
                            >
                                {{ $item->nombre }} — {{ $item->centroDeportivo?->nombre }} ($ {{ number_format((float) $item->precio, 0, ',', '.') }}/h)
                            </option>
                        @endforeach
                    </select>
                </div>
                <div class="col-md-4">
                    <label for="fecha_consulta" class="form-label fw-semibold mb-1">Fecha seleccionada</label>
                    <input type="date" id="fecha_consulta" class="form-control" value="{{ $fechaSeleccionada }}" min="{{ today()->toDateString() }}">
                </div>
                <div class="col-md-3">
                    <span class="form-label fw-semibold d-block mb-1">Tarifa por hora exacta</span>
                    <strong id="tarifaHoraLabel" class="h4 text-success mb-0">$ {{ number_format((float) $cancha->precio, 0, ',', '.') }}</strong>
                </div>
            </div>
        </div>

        <div class="row g-4">
            <div class="col-lg-6">
                <div class="card h-100 shadow-sm">
                    <div class="card-header bg-white fw-semibold d-flex justify-content-between align-items-center">
                        <span>1. Elige un día en el calendario</span>
                        <span class="badge bg-success" id="selectedDateBadge">{{ $fechaSeleccionada }}</span>
                    </div>
                    <div class="card-body">
                        <div id="calendar"></div>
                    </div>
                </div>
            </div>

            <div class="col-lg-6">
                <div class="card h-100 shadow-sm">
                    <div class="card-header bg-white fw-semibold d-flex justify-content-between align-items-center">
                        <span>2. Horarios exactos de 1 hora (06:00 - 22:00)</span>
                        <span class="small text-muted" id="slotsStatusInfo">Clic en un bloque libre</span>
                    </div>
                    <div class="card-body">
                        <div class="alert alert-info py-2 small mb-3">
                            Tiempo mínimo: <strong>1 hora</strong>. Las reservas se agendan únicamente en horas exactas (<strong>HH:00</strong>).
                        </div>

                        <div id="slotsContainer" class="row g-2">
                            @foreach ($bloques as $bloque)
                                @php($estado = $bloque['estado'])
                                @php($libre = $estado === 'disponible')
                                <div class="col-6 col-sm-4 col-md-3">
                                    <button
                                        type="button"
                                        class="btn w-100 py-2 {{ $libre ? 'btn-outline-success js-open-slot-modal' : ($estado === 'reservado' ? 'slot-btn-occupied' : 'slot-btn-past') }}"
                                        data-hour="{{ $bloque['hora_inicio'] }}"
                                        {{ $libre ? '' : 'disabled' }}
                                    >
                                        <span class="d-block fw-bold">{{ $bloque['hora_inicio'] }} - {{ $bloque['hora_fin'] }}</span>
                                        <small>{{ $libre ? 'Reservar' : ($bloque['motivo_bloqueo'] ?? ucfirst($estado)) }}</small>
                                    </button>
                                </div>
                            @endforeach
                        </div>

                        <div class="d-flex flex-wrap gap-3 mt-4 pt-3 border-top small text-muted">
                            <span><span class="badge bg-success me-1">Libre</span>Disponible (clic para reservar)</span>
                            <span><span class="badge bg-danger me-1">Ocupado</span>Reservado</span>
                            <span><span class="badge bg-secondary me-1">Pasado</span>Hora vencida</span>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <!-- Modal de Confirmación de Reserva y Simulación de Pago -->
    <div class="modal fade" id="bookingConfirmModal" tabindex="-1" aria-labelledby="bookingConfirmModalLabel" aria-hidden="true">
        <div class="modal-dialog modal-lg modal-dialog-scrollable modal-dialog-centered">
            <form action="{{ route('reservas.store') }}" method="POST" id="confirmBookingForm" class="modal-content">
                @csrf
                    <input type="hidden" name="cancha_id" id="modal_cancha_id" value="{{ $cancha->id }}">
                    <input type="hidden" name="fecha" id="modal_fecha" value="{{ $fechaSeleccionada }}">
                    <input type="hidden" name="hora_inicio" id="modal_hora_inicio" value="">

                    <div class="modal-header bg-success text-white">
                        <h2 class="modal-title h5 mb-0" id="bookingConfirmModalLabel">Confirmar Reserva y Pago</h2>
                        <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Cerrar"></button>
                    </div>

                    <div class="modal-body">
                        <div class="row g-3 mb-3">
                            <div class="col-md-6">
                                <label class="form-label small fw-semibold" for="modal_sede_display">Sede</label>
                                <input type="text" id="modal_sede_display" class="form-control bg-light" readonly>
                            </div>
                            <div class="col-md-6">
                                <label class="form-label small fw-semibold" for="modal_cancha_display">Cancha</label>
                                <input type="text" id="modal_cancha_display" class="form-control bg-light" readonly>
                            </div>
                            <div class="col-md-4">
                                <label class="form-label small fw-semibold" for="modal_fecha_display">Fecha exacta</label>
                                <input type="text" id="modal_fecha_display" class="form-control bg-light" readonly>
                            </div>
                            <div class="col-md-4">
                                <label class="form-label small fw-semibold" for="modal_hora_display">Hora de inicio (en punto)</label>
                                <input type="text" id="modal_hora_display" class="form-control bg-light fw-bold" readonly>
                            </div>
                            <div class="col-md-4">
                                <label class="form-label small fw-semibold" for="modal_duracion">Duración (mínimo 1 hora)</label>
                                <select name="duracion" id="modal_duracion" class="form-select" required>
                                    <option value="1">1 hora</option>
                                    <option value="2">2 horas</option>
                                    <option value="3">3 horas</option>
                                </select>
                            </div>
                        </div>

                        <div id="durationWarningBox" class="alert alert-danger py-2 small d-none"></div>

                        <div class="row g-3 mb-3">
                            <div class="col-md-4">
                                <label class="form-label small fw-semibold" for="modal_nombre_cliente">Nombre completo</label>
                                <input type="text" name="nombre_cliente" id="modal_nombre_cliente" class="form-control" value="{{ old('nombre_cliente', trim(auth()->user()->name . ' ' . auth()->user()->apellido)) }}" required>
                            </div>
                            <div class="col-md-4">
                                <label class="form-label small fw-semibold" for="modal_telefono_cliente">Teléfono</label>
                                <input type="tel" name="telefono_cliente" id="modal_telefono_cliente" class="form-control" value="{{ old('telefono_cliente', auth()->user()->telefono) }}" required>
                            </div>
                            <div class="col-md-4">
                                <label class="form-label small fw-semibold" for="modal_email_cliente">Correo electrónico</label>
                                <input type="email" name="email_cliente" id="modal_email_cliente" class="form-control" value="{{ old('email_cliente', auth()->user()->email) }}" required>
                            </div>
                        </div>

                        <hr>

                        <h3 class="h6 fw-bold text-success mb-3">Simulación de Pasarela de Pago</h3>
                        <div class="row g-3 align-items-center">
                            <div class="col-md-6">
                                <label class="form-label small fw-semibold" for="modal_metodo_pago">Método de Pago</label>
                                <select name="metodo_pago" id="modal_metodo_pago" class="form-select" required>
                                    <option value="Nequi">Nequi</option>
                                    <option value="Daviplata">Daviplata</option>
                                    <option value="PSE">PSE</option>
                                    <option value="Tarjeta">Tarjeta Crédito / Débito</option>
                                    <option value="Efectivo">Pagar en Sede (Efectivo)</option>
                                </select>
                            </div>
                            <div class="col-md-6">
                                <div class="p-3 bg-light border rounded d-flex justify-content-between align-items-center">
                                    <span class="fw-semibold">Total a pagar:</span>
                                    <strong id="modal_total_display" class="h4 text-success mb-0">$ 0</strong>
                                </div>
                            </div>
                        </div>

                        <div id="digitalGatewayBox" class="mt-3 p-3 border rounded bg-light">
                            <p class="small text-muted mb-2" id="gatewayHintText">
                                Simulación segura: al confirmar, el pago quedará aprobado inmediatamente en el sistema.
                            </p>
                            <div class="row g-2">
                                <div class="col-md-7">
                                    <label class="form-label small fw-semibold" for="modal_referencia_pago" id="referenciaLabel">Número de celular Nequi</label>
                                    <input
                                        type="text"
                                        name="referencia_pago"
                                        id="modal_referencia_pago"
                                        class="form-control"
                                        placeholder="Ej. 3001234567"
                                        required
                                    >
                                </div>
                                <div class="col-md-5 d-flex align-items-end">
                                    <span class="badge bg-success-subtle text-success border border-success w-100 py-2">
                                        Pago inmediato simulado
                                    </span>
                                </div>
                            </div>
                        </div>
                    </div>

                    <div class="modal-footer flex-column-reverse flex-sm-row gap-2">
                        <button type="button" class="btn btn-outline-secondary w-100 w-sm-auto" data-bs-dismiss="modal">Cancelar</button>
                        <button type="submit" id="modalSubmitBtn" class="btn btn-primary fw-semibold w-100 w-sm-auto">
                            Simular Pago y Confirmar Reserva
                        </button>
                    </div>
            </form>
        </div>
    </div>

    @include('partials.footer-onclick')

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
    <script src="https://cdn.jsdelivr.net/npm/fullcalendar@5.10.2/main.min.js"></script>
    <script>
        document.addEventListener('DOMContentLoaded', function () {
            const todayStr = "{{ today()->toDateString() }}";
            const canchaSelector = document.getElementById('canchaSelector');
            const fechaInput = document.getElementById('fecha_consulta');
            const selectedDateBadge = document.getElementById('selectedDateBadge');
            const slotsContainer = document.getElementById('slotsContainer');
            const slotsStatusInfo = document.getElementById('slotsStatusInfo');
            const tarifaHoraLabel = document.getElementById('tarifaHoraLabel');
            const headerCanchaNombre = document.getElementById('headerCanchaNombre');
            const headerSedeNombre = document.getElementById('headerSedeNombre');

            const modalEl = document.getElementById('bookingConfirmModal');
            const bookingModal = new bootstrap.Modal(modalEl);
            const modalCanchaId = document.getElementById('modal_cancha_id');
            const modalFecha = document.getElementById('modal_fecha');
            const modalHoraInicio = document.getElementById('modal_hora_inicio');
            const modalSedeDisplay = document.getElementById('modal_sede_display');
            const modalCanchaDisplay = document.getElementById('modal_cancha_display');
            const modalFechaDisplay = document.getElementById('modal_fecha_display');
            const modalHoraDisplay = document.getElementById('modal_hora_display');
            const modalDuracion = document.getElementById('modal_duracion');
            const modalTotalDisplay = document.getElementById('modal_total_display');
            const modalMetodoPago = document.getElementById('modal_metodo_pago');
            const digitalGatewayBox = document.getElementById('digitalGatewayBox');
            const modalReferenciaPago = document.getElementById('modal_referencia_pago');
            const referenciaLabel = document.getElementById('referenciaLabel');
            const modalSubmitBtn = document.getElementById('modalSubmitBtn');
            const durationWarningBox = document.getElementById('durationWarningBox');

            let currentBloques = @json($bloques);
            let selectedHour = '';

            function getSelectedCanchaMeta() {
                const option = canchaSelector.options[canchaSelector.selectedIndex];
                return {
                    id: canchaSelector.value,
                    nombre: option.dataset.nombre || '',
                    sede: option.dataset.sede || '',
                    ciudad: option.dataset.ciudad || '',
                    precio: Number(option.dataset.precio || 0),
                };
            }

            function highlightCalendarDay(dateStr) {
                document.querySelectorAll('#calendar .fc-daygrid-day').forEach(function (cell) {
                    cell.classList.toggle('fc-day-selected', cell.getAttribute('data-date') === dateStr);
                });
            }

            function canBookDuration(startHourStr, duracionHoras) {
                const startHour = Number(startHourStr.split(':')[0]);
                if (!Number.isInteger(startHour) || startHour + duracionHoras > 22) {
                    return { ok: false, reason: 'El rango excede la hora de cierre (22:00).' };
                }

                for (let offset = 0; offset < duracionHoras; offset++) {
                    const targetHour = String(startHour + offset).padStart(2, '0') + ':00';
                    const block = currentBloques.find(function (b) { return b.hora_inicio === targetHour; });
                    if (!block || block.estado !== 'disponible') {
                        return {
                            ok: false,
                            reason: 'La franja consecutiva ' + targetHour + ' no está disponible. Elige otra duración u otro horario.'
                        };
                    }
                }
                return { ok: true, reason: '' };
            }

            function refreshModalCalculations() {
                const meta = getSelectedCanchaMeta();
                const duracion = Number(modalDuracion.value || 1);
                modalTotalDisplay.textContent = '$ ' + (meta.precio * duracion).toLocaleString('es-CO');

                if (!selectedHour) {
                    return;
                }
                const check = canBookDuration(selectedHour, duracion);
                if (check.ok) {
                    durationWarningBox.classList.add('d-none');
                    durationWarningBox.textContent = '';
                    modalSubmitBtn.disabled = false;
                } else {
                    durationWarningBox.classList.remove('d-none');
                    durationWarningBox.textContent = check.reason;
                    modalSubmitBtn.disabled = true;
                }
            }

            function updatePaymentGatewayUI() {
                const method = modalMetodoPago.value;
                const isCash = method === 'Efectivo';

                digitalGatewayBox.classList.toggle('d-none', isCash);
                modalReferenciaPago.required = !isCash;

                if (isCash) {
                    modalSubmitBtn.textContent = 'Confirmar Reserva (Pago en Sede)';
                    return;
                }

                modalSubmitBtn.textContent = 'Simular Pago y Confirmar Reserva';
                if (method === 'Nequi' || method === 'Daviplata') {
                    referenciaLabel.textContent = 'Número de celular ' + method;
                    modalReferenciaPago.placeholder = 'Ej. 3001234567';
                } else if (method === 'Tarjeta') {
                    referenciaLabel.textContent = 'Últimos 4 dígitos o titular de tarjeta';
                    modalReferenciaPago.placeholder = 'Ej. 4242 - Titular';
                } else {
                    referenciaLabel.textContent = 'Banco / Referencia PSE';
                    modalReferenciaPago.placeholder = 'Ej. Bancolombia - PSE1234';
                }
            }

            function openConfirmationModal(hourStr) {
                const meta = getSelectedCanchaMeta();
                selectedHour = hourStr;

                modalCanchaId.value = meta.id;
                modalFecha.value = fechaInput.value;
                modalHoraInicio.value = hourStr;

                modalSedeDisplay.value = meta.sede + (meta.ciudad ? ' (' + meta.ciudad + ')' : '');
                modalCanchaDisplay.value = meta.nombre;
                modalFechaDisplay.value = fechaInput.value;
                modalHoraDisplay.value = hourStr + ' (hora exacta)';
                modalDuracion.value = '1';

                updatePaymentGatewayUI();
                refreshModalCalculations();
                bookingModal.show();
            }

            function bindSlotButtons() {
                document.querySelectorAll('.js-open-slot-modal').forEach(function (button) {
                    button.addEventListener('click', function () {
                        openConfirmationModal(button.getAttribute('data-hour'));
                    });
                });
            }

            function renderSlots(bloques) {
                currentBloques = Array.isArray(bloques) ? bloques : [];
                const nodes = currentBloques.map(function (bloque) {
                    const col = document.createElement('div');
                    col.className = 'col-6 col-sm-4 col-md-3';

                    const btn = document.createElement('button');
                    const libre = bloque.estado === 'disponible';
                    btn.type = 'button';
                    btn.className = 'btn w-100 py-2 ' + (
                        libre
                            ? 'btn-outline-success js-open-slot-modal'
                            : (bloque.estado === 'reservado' ? 'slot-btn-occupied' : 'slot-btn-past')
                    );
                    btn.setAttribute('data-hour', bloque.hora_inicio);
                    btn.disabled = !libre;

                    const title = document.createElement('span');
                    title.className = 'd-block fw-bold';
                    title.textContent = bloque.hora_inicio + ' - ' + bloque.hora_fin;

                    const sub = document.createElement('small');
                    sub.textContent = libre ? 'Reservar' : (bloque.motivo_bloqueo || bloque.estado);

                    btn.append(title, sub);
                    col.appendChild(btn);
                    return col;
                });

                slotsContainer.replaceChildren(...nodes);
                bindSlotButtons();
            }

            async function loadAvailability(dateStr) {
                const meta = getSelectedCanchaMeta();
                fechaInput.value = dateStr;
                selectedDateBadge.textContent = dateStr;
                highlightCalendarDay(dateStr);
                slotsStatusInfo.textContent = 'Consultando disponibilidad...';

                try {
                    const endpoint = '/canchas/' + encodeURIComponent(meta.id) + '/disponibilidad?fecha=' + encodeURIComponent(dateStr);
                    const response = await fetch(endpoint, { headers: { 'Accept': 'application/json' } });
                    if (!response.ok) {
                        slotsStatusInfo.textContent = 'Error al consultar disponibilidad';
                        return;
                    }
                    const payload = await response.json();
                    renderSlots(payload.bloques || []);
                    slotsStatusInfo.textContent = 'Actualizado (' + (payload.available_slots?.length || 0) + ' libres)';
                } catch {
                    slotsStatusInfo.textContent = 'Error de conexión';
                }
            }

            const calendarEl = document.getElementById('calendar');
            const calendar = new FullCalendar.Calendar(calendarEl, {
                initialView: 'dayGridMonth',
                initialDate: fechaInput.value || todayStr,
                locale: 'es',
                firstDay: 1,
                headerToolbar: {
                    left: 'prev,next today',
                    center: 'title',
                    right: ''
                },
                buttonText: {
                    today: 'Hoy'
                },
                validRange: {
                    start: todayStr
                },
                events: function (info, successCallback, failureCallback) {
                    const url = "{{ route('reservas.getReservas') }}?cancha_id=" + encodeURIComponent(canchaSelector.value);
                    fetch(url, { headers: { 'Accept': 'application/json' } })
                        .then(function (r) { return r.json(); })
                        .then(successCallback)
                        .catch(failureCallback);
                },
                dateClick: function (info) {
                    if (info.dateStr < todayStr) {
                        return;
                    }
                    loadAvailability(info.dateStr);
                },
                datesSet: function () {
                    highlightCalendarDay(fechaInput.value);
                }
            });
            calendar.render();
            highlightCalendarDay(fechaInput.value);

            canchaSelector.addEventListener('change', function () {
                const meta = getSelectedCanchaMeta();
                headerCanchaNombre.textContent = meta.nombre;
                headerSedeNombre.textContent = meta.sede + (meta.ciudad ? ' · ' + meta.ciudad : '');
                tarifaHoraLabel.textContent = '$ ' + meta.precio.toLocaleString('es-CO');
                calendar.refetchEvents();
                loadAvailability(fechaInput.value);
            });

            fechaInput.addEventListener('change', function () {
                if (!fechaInput.value || fechaInput.value < todayStr) {
                    fechaInput.value = todayStr;
                }
                calendar.gotoDate(fechaInput.value);
                loadAvailability(fechaInput.value);
            });

            modalDuracion.addEventListener('change', refreshModalCalculations);
            modalMetodoPago.addEventListener('change', updatePaymentGatewayUI);

            bindSlotButtons();
            updatePaymentGatewayUI();
        });
    </script>
</body>
</html>
