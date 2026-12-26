<?php

namespace App\Http\Controllers;

use App\Models\Cancha;
use App\Models\CentroDeportivo;
use App\Services\CatalogManagementService;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\View\View;

class CanchaController extends Controller
{
    public function __construct(
        private readonly CatalogManagementService $catalogManagementService
    ) {
    }
    public function CanchasUser(Request $request): View|RedirectResponse
    {
        $centroDeportivoId = $request->integer('centro_deportivo_id');
        $centroDeportivo = CentroDeportivo::with([
            'municipio',
            'canchas' => fn ($query) => $query->where('activo', true)->orderBy('nombre'),
        ])->where('activo', true)->find($centroDeportivoId);

        if (! $centroDeportivo) {
            return redirect()
                ->route('listaCentrosDeportivosWelcome')
                ->with('error', 'Centro deportivo no encontrado o inactivo.');
        }

        $canchas = $centroDeportivo->canchas;

        return view('canchas', compact('centroDeportivo', 'canchas'));
    }

    public function listarCanchas(Request $request): View|RedirectResponse
    {
        $centroDeportivoId = $request->integer('centro_deportivo_id');
        $centroDeportivo = CentroDeportivo::with('municipio')
            ->where('activo', true)
            ->find($centroDeportivoId);

        if (! $centroDeportivo) {
            return redirect()
                ->route('listaCentrosDeportivosuser')
                ->with('error', 'Selecciona una sede activa para ver sus canchas.');
        }

        $canchas = Cancha::with('centroDeportivo.municipio')
            ->where('centro_deportivo_id', $centroDeportivo->id)
            ->where('activo', true)
            ->orderBy('nombre')
            ->get();

        return view('onclick.nosotros.listaCancha', compact('canchas', 'centroDeportivo'));
    }

    public function listar(Request $request): View
    {
        $centrosDeportivos = CentroDeportivo::with('municipio')->orderBy('nombre')->get();
        $query = Cancha::with('centroDeportivo.municipio')->orderBy('nombre');

        if ($request->filled('centro_deportivo_id')) {
            $query->where('centro_deportivo_id', $request->integer('centro_deportivo_id'));
        }

        $canchas = $query->get();

        return view('admin.SuperAdmin.canchas.listaCancha', compact('centrosDeportivos', 'canchas'));
    }

    public function create(): View
    {
        $centrosDeportivos = CentroDeportivo::with('municipio')
            ->where('activo', true)
            ->orderBy('nombre')
            ->get();

        return view('admin.SuperAdmin.canchas.create', compact('centrosDeportivos'));
    }

    public function store(Request $request): RedirectResponse
    {
        $validated = $request->validate([
            'centro_deportivo_id' => ['required', 'integer', 'exists:centro_deportivos,id'],
            'nombre' => ['required', 'string', 'max:255'],
            'precio' => ['required', 'integer', 'min:1000'],
            'descripcion' => ['nullable', 'string', 'max:1000'],
            'imagen' => ['nullable', 'image', 'mimes:jpeg,png,jpg,gif,webp', 'max:2048'],
        ]);

        $nombreArchivo = 'can1.jpg';
        if ($request->hasFile('imagen')) {
            $file = $request->file('imagen');
            $nombreArchivo = time().'_'.$file->getClientOriginalName();
            $file->move(public_path('img'), $nombreArchivo);
        }

        Cancha::create([
            'centro_deportivo_id' => $validated['centro_deportivo_id'],
            'nombre' => $validated['nombre'],
            'precio' => $validated['precio'],
            'descripcion' => $validated['descripcion'] ?? '',
            'imagen' => $nombreArchivo,
            'activo' => true,
        ]);

        return redirect()
            ->route('canchas.listar')
            ->with('success', 'Cancha creada con éxito.');
    }

    public function show(string $id): RedirectResponse
    {
        return redirect()->route('canchas.edit', $id);
    }

    public function edit(string $id): View
    {
        $cancha = Cancha::findOrFail($id);
        $centrosDeportivos = CentroDeportivo::with('municipio')
            ->where('activo', true)
            ->orderBy('nombre')
            ->get();

        return view('admin.SuperAdmin.canchas.edit', compact('cancha', 'centrosDeportivos'));
    }

    public function update(Request $request, string $id): RedirectResponse
    {
        $validated = $request->validate([
            'centro_deportivo_id' => ['required', 'integer', 'exists:centro_deportivos,id'],
            'nombre' => ['required', 'string', 'max:255'],
            'precio' => ['required', 'integer', 'min:1000'],
            'descripcion' => ['nullable', 'string', 'max:1000'],
            'activo' => ['nullable', 'boolean'],
            'imagen' => ['nullable', 'image', 'mimes:jpeg,png,jpg,gif,webp', 'max:2048'],
        ]);

        $cancha = Cancha::findOrFail($id);
        $data = [
            'centro_deportivo_id' => $validated['centro_deportivo_id'],
            'nombre' => $validated['nombre'],
            'precio' => $validated['precio'],
            'descripcion' => $validated['descripcion'] ?? '',
            'activo' => $request->boolean('activo', $cancha->activo),
        ];

        if ($request->hasFile('imagen')) {
            $file = $request->file('imagen');
            $nombreArchivo = time().'_'.$file->getClientOriginalName();
            $file->move(public_path('img'), $nombreArchivo);
            $data['imagen'] = $nombreArchivo;
        }

        $cancha->update($data);

        return redirect()
            ->route('canchas.listar')
            ->with('success', 'Cancha actualizada exitosamente.');
    }

    public function toggleEstado(string $id): RedirectResponse
    {
        $cancha = Cancha::findOrFail($id);
        $cancha->forceFill(['activo' => ! $cancha->activo])->save();

        $estadoTexto = $cancha->activo ? 'activada' : 'puesta en mantenimiento';

        return redirect()
            ->route('canchas.listar')
            ->with('success', "La cancha {$cancha->nombre} fue {$estadoTexto}.");
    }

    public function destroy(string $id): RedirectResponse
    {
        $cancha = Cancha::findOrFail($id);
        $result = $this->catalogManagementService->removeCancha($cancha);

        $flashKey = $result['action'] === 'deleted' ? 'success' : 'warning';

        return redirect()
            ->route('canchas.listar')
            ->with($flashKey, $result['message']);
    }
}
