<?php

namespace App\Services;

use App\Models\Cancha;
use App\Models\CentroDeportivo;
use App\Models\Pago;
use App\Models\Reserva;
use App\Models\User;
use Carbon\Carbon;

class DashboardStatsService
{
    /**
     * Calcula todas las KPIs y series para los 3 gráficos del dashboard administrativo.
     * Agrupación temporal en PHP para total compatibilidad con MySQL 8 (Aiven, ONLY_FULL_GROUP_BY)
     * y SQLite (:memory: en pruebas automatizadas).
     *
     * @return array<string, mixed>
     */
    public function getStats(): array
    {
        $now = Carbon::now(config('app.timezone', 'America/Bogota'));
        $startOfSixMonths = $now->copy()->startOfMonth()->subMonths(5);

        $pagosPagados = Pago::query()
            ->where('estado', Pago::ESTADO_PAGADO)
            ->get(['monto', 'fecha_pago', 'created_at']);

        $ingresosTotalAcumulado = 0.0;
        $ingresosMesActual = 0.0;

        $monthNamesShort = [
            1 => 'Ene', 2 => 'Feb', 3 => 'Mar', 4 => 'Abr',
            5 => 'May', 6 => 'Jun', 7 => 'Jul', 8 => 'Ago',
            9 => 'Sep', 10 => 'Oct', 11 => 'Nov', 12 => 'Dic',
        ];
        $monthNamesFull = [
            1 => 'Enero', 2 => 'Febrero', 3 => 'Marzo', 4 => 'Abril',
            5 => 'Mayo', 6 => 'Junio', 7 => 'Julio', 8 => 'Agosto',
            9 => 'Septiembre', 10 => 'Octubre', 11 => 'Noviembre', 12 => 'Diciembre',
        ];

        $monthlyBuckets = [];
        for ($i = 5; $i >= 0; $i--) {
            $cursor = $now->copy()->startOfMonth()->subMonths($i);
            $key = $cursor->format('Y-m');
            $monthlyBuckets[$key] = [
                'key' => $key,
                'label' => $monthNamesShort[(int) $cursor->month],
                'full_label' => $monthNamesFull[(int) $cursor->month].' '.$cursor->year,
                'total' => 0.0,
                'cantidad_pagos' => 0,
            ];
        }

        $currentMonthKey = $now->format('Y-m');

        foreach ($pagosPagados as $pago) {
            $monto = (float) $pago->monto;
            $ingresosTotalAcumulado += $monto;

            $rawDate = $pago->fecha_pago ?? $pago->created_at;
            if (! $rawDate) {
                continue;
            }
            $date = Carbon::parse($rawDate)->setTimezone($now->getTimezone());
            $bucketKey = $date->format('Y-m');

            if ($bucketKey === $currentMonthKey) {
                $ingresosMesActual += $monto;
            }

            if ($date->greaterThanOrEqualTo($startOfSixMonths) && isset($monthlyBuckets[$bucketKey])) {
                $monthlyBuckets[$bucketKey]['total'] += $monto;
                $monthlyBuckets[$bucketKey]['cantidad_pagos']++;
            }
        }

        $ingresosPorMes = array_values(array_map(static function (array $row): array {
            $row['total'] = round($row['total'], 2);

            return $row;
        }, $monthlyBuckets));

        $reservas = Reserva::with(['cancha:id,nombre,centro_deportivo_id', 'cancha.centroDeportivo:id,nombre'])
            ->get(['id', 'cancha_id', 'fecha_reserva', 'total_precio', 'estado']);

        $reservasHoy = 0;
        $reservasMesActual = 0;
        $desgloseMes = [
            'confirmadas' => 0,
            'pendientes' => 0,
            'canceladas' => 0,
            'finalizadas' => 0,
        ];

        $canchasCount = [];
        $weekdays = [
            1 => ['day_iso' => 1, 'key' => 'lun', 'label' => 'Lun', 'full_label' => 'Lunes', 'reservas_count' => 0],
            2 => ['day_iso' => 2, 'key' => 'mar', 'label' => 'Mar', 'full_label' => 'Martes', 'reservas_count' => 0],
            3 => ['day_iso' => 3, 'key' => 'mie', 'label' => 'Mié', 'full_label' => 'Miércoles', 'reservas_count' => 0],
            4 => ['day_iso' => 4, 'key' => 'jue', 'label' => 'Jue', 'full_label' => 'Jueves', 'reservas_count' => 0],
            5 => ['day_iso' => 5, 'key' => 'vie', 'label' => 'Vie', 'full_label' => 'Viernes', 'reservas_count' => 0],
            6 => ['day_iso' => 6, 'key' => 'sab', 'label' => 'Sáb', 'full_label' => 'Sábado', 'reservas_count' => 0],
            7 => ['day_iso' => 7, 'key' => 'dom', 'label' => 'Dom', 'full_label' => 'Domingo', 'reservas_count' => 0],
        ];

        $todayStr = $now->toDateString();

        foreach ($reservas as $reserva) {
            $estado = strtolower((string) $reserva->estado);
            $fecha = $reserva->fecha_reserva
                ? Carbon::parse($reserva->fecha_reserva)->setTimezone($now->getTimezone())
                : null;

            if ($fecha) {
                if ($fecha->toDateString() === $todayStr && $estado !== Reserva::ESTADO_CANCELADA) {
                    $reservasHoy++;
                }

                if ($fecha->format('Y-m') === $currentMonthKey) {
                    $reservasMesActual++;
                    match ($estado) {
                        Reserva::ESTADO_CONFIRMADA => $desgloseMes['confirmadas']++,
                        Reserva::ESTADO_PENDIENTE => $desgloseMes['pendientes']++,
                        Reserva::ESTADO_CANCELADA => $desgloseMes['canceladas']++,
                        Reserva::ESTADO_FINALIZADA => $desgloseMes['finalizadas']++,
                        default => null,
                    };
                }
            }

            // Los gráficos de demanda y canchas solo consideran reservas válidas (no canceladas).
            if ($estado === Reserva::ESTADO_CANCELADA) {
                continue;
            }

            if ($fecha) {
                $isoDay = (int) $fecha->dayOfWeekIso;
                if (isset($weekdays[$isoDay])) {
                    $weekdays[$isoDay]['reservas_count']++;
                }
            }

            if ($reserva->cancha_id) {
                $cId = (int) $reserva->cancha_id;
                if (! isset($canchasCount[$cId])) {
                    $canchasCount[$cId] = [
                        'cancha_id' => $cId,
                        'nombre' => $reserva->cancha?->nombre ?? "Cancha #{$cId}",
                        'sede' => $reserva->cancha?->centroDeportivo?->nombre ?? 'Sin sede',
                        'reservas_count' => 0,
                        'ingresos' => 0.0,
                    ];
                }
                $canchasCount[$cId]['reservas_count']++;
                $canchasCount[$cId]['ingresos'] += (float) $reserva->total_precio;
            }
        }

        usort($canchasCount, static function (array $a, array $b): int {
            if ($b['reservas_count'] !== $a['reservas_count']) {
                return $b['reservas_count'] <=> $a['reservas_count'];
            }

            return $b['ingresos'] <=> $a['ingresos'];
        });

        $canchasMasSolicitadas = array_map(static function (array $row): array {
            $row['ingresos'] = round($row['ingresos'], 2);

            return $row;
        }, array_slice($canchasCount, 0, 8));

        return [
            'kpis' => [
                'ingresos_mes_actual' => round($ingresosMesActual, 2),
                'ingresos_total_acumulado' => round($ingresosTotalAcumulado, 2),
                'pagos_pendientes' => Pago::where('estado', Pago::ESTADO_PENDIENTE)->count(),
                'reservas_hoy' => $reservasHoy,
                'reservas_mes_actual' => $reservasMesActual,
                'reservas_mes_desglose' => $desgloseMes,
                'sedes_activas' => CentroDeportivo::where('activo', true)->count(),
                'sedes_total' => CentroDeportivo::count(),
                'canchas_activas' => Cancha::where('activo', true)->count(),
                'canchas_total' => Cancha::count(),
                'usuarios_total' => User::count(),
            ],
            'ingresos_por_mes' => $ingresosPorMes,
            'canchas_mas_solicitadas' => $canchasMasSolicitadas,
            'demanda_por_dia' => array_values($weekdays),
            'generado_en' => $now->toIso8601String(),
        ];
    }
}
