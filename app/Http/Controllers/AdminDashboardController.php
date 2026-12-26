<?php

namespace App\Http\Controllers;

use App\Models\Cancha;
use App\Models\CentroDeportivo;
use App\Models\Factura;
use App\Models\Pago;
use App\Models\Reserva;
use App\Models\TipoPersona;
use App\Models\User;
use App\Services\DashboardStatsService;
use App\Services\ReservaService;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Str;
use Illuminate\Validation\Rule;
use Illuminate\View\View;

class AdminDashboardController extends Controller
{
    public function __construct(
        private readonly ReservaService $reservaService,
        private readonly DashboardStatsService $dashboardStatsService
    ) {
    }

    public function index(): View
    {
        $stats = $this->dashboardStatsService->getStats();
        $metrics = $stats['kpis'];

        $recentReservas = Reserva::with(['cancha.centroDeportivo', 'pago', 'factura'])
            ->latest('id')
            ->limit(8)
            ->get();

        return view('admin.SuperAdmin.dashboard', compact('metrics', 'stats', 'recentReservas'));
    }

    public function reservas(Request $request): View
    {
        $query = Reserva::with(['cancha.centroDeportivo.municipio', 'pago', 'factura', 'user'])
            ->latest('fecha_reserva');

        if ($request->filled('fecha')) {
            $query->whereDate('fecha_reserva', $request->string('fecha')->toString());
        }
        if ($request->filled('cancha_id')) {
            $query->where('cancha_id', $request->integer('cancha_id'));
        }
        if ($request->filled('estado')) {
            $query->where('estado', $request->string('estado')->toString());
        }

        $reservas = $query->get();
        $canchas = Cancha::with('centroDeportivo.municipio')->where('activo', true)->orderBy('nombre')->get();

        return view('admin.SuperAdmin.reservas.index', compact('reservas', 'canchas'));
    }

    public function storeReservaManual(Request $request): RedirectResponse
    {
        $validated = $request->validate([
            'cancha_id' => ['required', 'integer', 'exists:canchas,id'],
            'nombre_cliente' => ['required', 'string', 'max:255'],
            'telefono_cliente' => ['required', 'string', 'max:20'],
            'email_cliente' => ['required', 'email', 'max:255'],
            'fecha' => ['nullable', 'date_format:Y-m-d'],
            'hora_inicio' => ['nullable', 'regex:/^([01]\d|2[0-3]):00$/'],
            'fecha_reserva' => ['required_without_all:fecha,hora_inicio', 'nullable', 'date'],
            'duracion' => ['required', 'integer', 'min:1', 'max:6'],
            'metodo_pago' => ['nullable', 'string', 'max:50'],
            'referencia_pago' => ['nullable', 'string', 'max:100'],
        ], [
            'hora_inicio.regex' => 'Solo se permiten horas exactas en punto (HH:00).',
            'duracion.min' => 'La duración mínima de reserva es de 1 hora.',
        ]);

        $result = $this->reservaService->createReserva($validated, $request->user());

        if (! $result['success']) {
            return back()
                ->withInput()
                ->with('booking_conflict', [
                    'message' => $result['message'],
                    'available_slots' => $result['available_slots'] ?? [],
                ]);
        }

        return redirect()
            ->route('admin.reservas.index')
            ->with('success', $result['message'].' Comprobante: '.$result['reserva']->codigo_comprobante);
    }

    public function cancelarReserva(Request $request, int $id): RedirectResponse
    {
        $validated = $request->validate([
            'motivo_cancelacion' => ['required', 'string', 'min:5', 'max:255'],
        ]);

        $reserva = Reserva::findOrFail($id);
        $this->reservaService->cancelReserva($reserva, $validated['motivo_cancelacion']);

        return redirect()
            ->route('admin.reservas.index')
            ->with('success', 'Reserva cancelada lógicamente manteniendo trazabilidad.');
    }

    public function pagos(Request $request): View
    {
        $query = Pago::with(['reserva.cancha.centroDeportivo', 'user'])->latest('id');

        if ($request->filled('estado_pago')) {
            $query->where('estado', ucfirst(strtolower($request->string('estado_pago')->toString())));
        }

        $pagos = $query->get();
        $totalRecaudado = (float) Pago::where('estado', Pago::ESTADO_PAGADO)->sum('monto');

        return view('admin.SuperAdmin.pagos.index', compact('pagos', 'totalRecaudado'));
    }

    public function updatePago(Request $request, int $id): RedirectResponse
    {
        $validated = $request->validate([
            'estado' => ['required', Rule::in([
                Pago::ESTADO_PENDIENTE,
                Pago::ESTADO_PAGADO,
                Pago::ESTADO_REEMBOLSADO,
            ])],
        ]);

        $pago = Pago::findOrFail($id);
        $nuevoEstado = $validated['estado'];

        $updateData = ['estado' => $nuevoEstado];
        if ($nuevoEstado === Pago::ESTADO_PAGADO) {
            $updateData['fecha_pago'] = $pago->fecha_pago ?? now();
            $updateData['codigo_transaccion'] = $pago->codigo_transaccion
                ?? sprintf('TXN-%s-%s', now()->format('Ymd'), strtoupper(Str::random(6)));
        }

        $pago->forceFill($updateData)->save();

        if ($pago->reserva_id) {
            Factura::where('reserva_id', $pago->reserva_id)->update([
                'estado_pago' => strtolower($nuevoEstado),
                'estadodepago' => strtolower($nuevoEstado),
            ]);
        }

        return redirect()
            ->route('admin.pagos.index')
            ->with('success', 'Estado de pago actualizado correctamente.');
    }

    public function usuarios(): View
    {
        $usuarios = User::with(['tipoPersona', 'municipio.departamento'])
            ->orderBy('name')
            ->get();

        return view('admin.SuperAdmin.usuarios.index', compact('usuarios'));
    }

    public function updateUsuarioRol(Request $request, int $id): RedirectResponse
    {
        $validated = $request->validate([
            'role' => ['required', Rule::in([User::ROLE_USUARIO, User::ROLE_ADMINISTRADOR])],
        ]);

        $targetUser = User::findOrFail($id);

        if ($targetUser->id === $request->user()->id && $validated['role'] !== User::ROLE_ADMINISTRADOR) {
            return back()->with('error', 'No puedes quitarte el rol de Administrador a ti mismo.');
        }

        $roleId = TipoPersona::firstOrCreate(['tipo_persona' => $validated['role']])->id;
        $targetUser->forceFill(['tipo_persona_id' => $roleId])->save();

        return redirect()
            ->route('admin.usuarios.index')
            ->with('success', "Rol de {$targetUser->name} actualizado a {$validated['role']}.");
    }

    public function toggleUsuarioEstado(Request $request, int $id): RedirectResponse
    {
        $targetUser = User::findOrFail($id);

        if ($targetUser->id === $request->user()->id) {
            return back()->with('error', 'No puedes desactivar tu propia cuenta.');
        }

        $targetUser->forceFill(['activo' => ! $targetUser->activo])->save();

        return redirect()
            ->route('admin.usuarios.index')
            ->with('success', 'Estado de la cuenta actualizado.');
    }
}
