@extends('admin.layouts.app')

@section('content')
<div class="page-inner">
    <div class="page-header d-flex flex-wrap justify-content-between align-items-center mb-3" style="gap: 0.5rem;">
        <div>
            <h4 class="page-title mb-0">Dashboard Administrativo</h4>
            <small class="text-muted">Datos en tiempo real compartidos con Web y App Android</small>
        </div>
        <div class="d-flex flex-wrap" style="gap: 0.5rem;">
            <a href="{{ route('centroDeportivo.create') }}" class="btn btn-primary btn-sm">+ Nueva Sede</a>
            <a href="{{ route('canchas.create') }}" class="btn btn-primary btn-sm">+ Nueva Cancha</a>
            <a href="{{ route('admin.reservas.index') }}" class="btn btn-outline-primary btn-sm">Reservas</a>
            <a href="{{ route('admin.pagos.index') }}" class="btn btn-outline-primary btn-sm">Pagos</a>
            <a href="{{ route('admin.usuarios.index') }}" class="btn btn-outline-primary btn-sm">Usuarios</a>
        </div>
    </div>

    {{-- Tarjetas KPI --}}
    <div class="row">
        <div class="col-12 col-sm-6 col-xl-3 mb-3">
            <div class="card card-stats card-round h-100 mb-0">
                <div class="card-body">
                    <p class="card-category mb-1">Ingresos del Mes</p>
                    <h4 class="card-title text-success mb-1">$ {{ number_format($metrics['ingresos_mes_actual'], 0, ',', '.') }}</h4>
                    <small class="text-muted">
                        Acumulado: $ {{ number_format($metrics['ingresos_total_acumulado'], 0, ',', '.') }}
                    </small>
                </div>
            </div>
        </div>
        <div class="col-12 col-sm-6 col-xl-3 mb-3">
            <div class="card card-stats card-round h-100 mb-0">
                <div class="card-body">
                    <p class="card-category mb-1">Reservas del Mes</p>
                    <h4 class="card-title mb-1">{{ $metrics['reservas_mes_actual'] }}</h4>
                    <small class="text-muted">
                        {{ $metrics['reservas_mes_desglose']['confirmadas'] }} conf. ·
                        {{ $metrics['reservas_mes_desglose']['pendientes'] }} pend. ·
                        {{ $metrics['reservas_mes_desglose']['canceladas'] }} canc.
                    </small>
                </div>
            </div>
        </div>
        <div class="col-12 col-sm-6 col-xl-3 mb-3">
            <div class="card card-stats card-round h-100 mb-0">
                <div class="card-body">
                    <p class="card-category mb-1">Sedes y Canchas Activas</p>
                    <h4 class="card-title mb-1">{{ $metrics['sedes_activas'] }} sedes · {{ $metrics['canchas_activas'] }} canchas</h4>
                    <small class="text-muted">
                        Total: {{ $metrics['sedes_total'] }} sedes / {{ $metrics['canchas_total'] }} canchas
                    </small>
                </div>
            </div>
        </div>
        <div class="col-12 col-sm-6 col-xl-3 mb-3">
            <div class="card card-stats card-round h-100 mb-0">
                <div class="card-body">
                    <p class="card-category mb-1">Usuarios / Pagos Pend.</p>
                    <h4 class="card-title mb-1">{{ $metrics['usuarios_total'] }} usuarios</h4>
                    <small class="text-muted">
                        {{ $metrics['pagos_pendientes'] }} pago(s) pendiente(s) · {{ $metrics['reservas_hoy'] }} hoy
                    </small>
                </div>
            </div>
        </div>
    </div>

    {{-- Gráficos estadísticos --}}
    @php
        $hasIngresosData = collect($stats['ingresos_por_mes'])->sum('total') > 0;
        $hasCanchasData = count($stats['canchas_mas_solicitadas']) > 0;
        $hasDiasData = collect($stats['demanda_por_dia'])->sum('reservas_count') > 0;
    @endphp

    <div class="row mt-1">
        <div class="col-12 col-lg-6 mb-4">
            <div class="card h-100 mb-0">
                <div class="card-header">
                    <div class="card-title mb-0">Pagos Confirmados (Últimos 6 Meses)</div>
                    <small class="text-muted">Solo pagos con estado Pagado</small>
                </div>
                <div class="card-body">
                    @if ($hasIngresosData)
                        <div style="position: relative; height: 260px;">
                            <canvas id="chartIngresosMes"></canvas>
                        </div>
                    @else
                        <div class="text-center text-muted py-5">
                            Aún no hay pagos confirmados en los últimos 6 meses.
                        </div>
                    @endif
                </div>
            </div>
        </div>

        <div class="col-12 col-lg-6 mb-4">
            <div class="card h-100 mb-0">
                <div class="card-header">
                    <div class="card-title mb-0">Demanda por Día de la Semana</div>
                    <small class="text-muted">Reservas válidas (excluye canceladas)</small>
                </div>
                <div class="card-body">
                    @if ($hasDiasData)
                        <div style="position: relative; height: 260px;">
                            <canvas id="chartDemandaDia"></canvas>
                        </div>
                    @else
                        <div class="text-center text-muted py-5">
                            Aún no hay reservas válidas para analizar por día.
                        </div>
                    @endif
                </div>
            </div>
        </div>

        <div class="col-12 mb-4">
            <div class="card mb-0">
                <div class="card-header">
                    <div class="card-title mb-0">Canchas Más Solicitadas (Top 8)</div>
                    <small class="text-muted">Cantidad de reservas válidas por cancha</small>
                </div>
                <div class="card-body">
                    @if ($hasCanchasData)
                        <div style="position: relative; height: {{ max(220, count($stats['canchas_mas_solicitadas']) * 40) }}px;">
                            <canvas id="chartCanchasTop"></canvas>
                        </div>
                    @else
                        <div class="text-center text-muted py-5">
                            Aún no hay reservas suficientes para calcular el ranking de canchas.
                        </div>
                    @endif
                </div>
            </div>
        </div>
    </div>

    <div class="card">
        <div class="card-header">
            <div class="card-title">Reservas Recientes (Web / APK / Escritorio)</div>
        </div>
        <div class="card-body">
            <div class="table-responsive">
                <table class="table table-hover">
                    <thead>
                        <tr>
                            <th>Código</th>
                            <th>Cliente</th>
                            <th>Sede / Cancha</th>
                            <th>Fecha y Hora</th>
                            <th>Total</th>
                            <th>Estado</th>
                            <th>Pago</th>
                        </tr>
                    </thead>
                    <tbody>
                        @forelse ($recentReservas as $reserva)
                            <tr>
                                <td><strong>{{ $reserva->codigo_comprobante ?? '#'.$reserva->id }}</strong></td>
                                <td>{{ $reserva->nombre_cliente }}</td>
                                <td>{{ $reserva->cancha?->centroDeportivo?->nombre }} - {{ $reserva->cancha?->nombre }}</td>
                                <td>{{ optional($reserva->fecha_reserva)->format('d/m/Y H:i') }} ({{ $reserva->duracion }}h)</td>
                                <td>$ {{ number_format((float) $reserva->total_precio, 0, ',', '.') }}</td>
                                <td>
                                    <span class="badge badge-{{ $reserva->estado === 'cancelada' ? 'danger' : ($reserva->estado === 'pendiente' ? 'warning' : 'success') }}">
                                        {{ ucfirst($reserva->estado) }}
                                    </span>
                                </td>
                                <td>
                                    @php($estadoPago = $reserva->pago?->estado ?? ucfirst($reserva->factura?->estado_pago ?? $reserva->factura?->estadodepago ?? 'Pendiente'))
                                    <span class="badge badge-{{ strtolower($estadoPago) === 'pagado' ? 'success' : (strtolower($estadoPago) === 'reembolsado' ? 'info' : 'warning') }}">
                                        {{ $estadoPago }}
                                    </span>
                                </td>
                            </tr>
                        @empty
                            <tr>
                                <td colspan="7" class="text-center text-muted">Aún no hay reservas registradas.</td>
                            </tr>
                        @endforelse
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</div>
@endsection

@push('scripts')
<script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.7/dist/chart.umd.min.js"></script>
<script>
    (function () {
        if (typeof Chart === 'undefined') return;

        const stats = @json($stats);
        const brandGreen = '#3b5d50';
        const brandGreenSoft = 'rgba(59, 93, 80, 0.85)';
        const brandGold = '#f9bf29';
        const copFormat = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 });

        const ingresosCanvas = document.getElementById('chartIngresosMes');
        if (ingresosCanvas && stats.ingresos_por_mes.length > 0) {
            new Chart(ingresosCanvas, {
                type: 'bar',
                data: {
                    labels: stats.ingresos_por_mes.map(i => i.label),
                    datasets: [{
                        label: 'Ingresos confirmados',
                        data: stats.ingresos_por_mes.map(i => i.total),
                        backgroundColor: brandGreenSoft,
                        borderColor: brandGreen,
                        borderWidth: 1,
                        borderRadius: 6,
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        legend: { display: false },
                        tooltip: {
                            callbacks: {
                                label: ctx => copFormat.format(ctx.parsed.y || 0)
                            }
                        }
                    },
                    scales: {
                        y: {
                            beginAtZero: true,
                            ticks: { callback: v => copFormat.format(v) }
                        }
                    }
                }
            });
        }

        const diasCanvas = document.getElementById('chartDemandaDia');
        if (diasCanvas && stats.demanda_por_dia.length > 0) {
            new Chart(diasCanvas, {
                type: 'bar',
                data: {
                    labels: stats.demanda_por_dia.map(d => d.label),
                    datasets: [{
                        label: 'Reservas válidas',
                        data: stats.demanda_por_dia.map(d => d.reservas_count),
                        backgroundColor: stats.demanda_por_dia.map((d, idx) => idx >= 4 ? brandGold : brandGreenSoft),
                        borderRadius: 6,
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: { legend: { display: false } },
                    scales: {
                        y: {
                            beginAtZero: true,
                            ticks: { precision: 0 }
                        }
                    }
                }
            });
        }

        const canchasCanvas = document.getElementById('chartCanchasTop');
        if (canchasCanvas && stats.canchas_mas_solicitadas.length > 0) {
            new Chart(canchasCanvas, {
                type: 'bar',
                data: {
                    labels: stats.canchas_mas_solicitadas.map(c => `${c.nombre} (${c.sede})`),
                    datasets: [{
                        label: 'Reservas',
                        data: stats.canchas_mas_solicitadas.map(c => c.reservas_count),
                        backgroundColor: brandGreenSoft,
                        borderColor: brandGreen,
                        borderWidth: 1,
                        borderRadius: 6,
                    }]
                },
                options: {
                    indexAxis: 'y',
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        legend: { display: false },
                        tooltip: {
                            callbacks: {
                                afterLabel: ctx => {
                                    const item = stats.canchas_mas_solicitadas[ctx.dataIndex];
                                    return item ? 'Valor reservas: ' + copFormat.format(item.ingresos || 0) : '';
                                }
                            }
                        }
                    },
                    scales: {
                        x: {
                            beginAtZero: true,
                            ticks: { precision: 0 }
                        }
                    }
                }
            });
        }
    })();
</script>
@endpush
