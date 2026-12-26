<?php

namespace App\Http\Controllers;

use App\Models\CentroDeportivo;
use App\Models\Municipio;
use App\Services\CatalogManagementService;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Validation\Rule;
use Illuminate\View\View;

class CentroDeportivoController extends Controller
{
    public function __construct(
        private readonly CatalogManagementService $catalogManagementService
    ) {
    }
    public function listaCentrosDeportivosWelcome(Request $request): View
    {
        $centrosDeportivos = $this->filterPublicSedes($request);
        $ciudades = $this->getAvailableCities();
        $ciudadSeleccionada = $request->string('ciudad')->toString();

        return view('listaCentrosDeportivosWelcome', compact('centrosDeportivos', 'ciudades', 'ciudadSeleccionada'));
    }

    public function listaCentrosDeportivos(): View
    {
        $centrosDeportivos = CentroDeportivo::with('municipio.departamento')
            ->orderBy('nombre')
            ->get();

        return view('admin.SuperAdmin.listaCentrosDeportivos', compact('centrosDeportivos'));
    }

    public function listaCentrosDeportivosuser(Request $request): View
    {
        $centrosDeportivos = $this->filterPublicSedes($request);
        $ciudades = $this->getAvailableCities();
        $ciudadSeleccionada = $request->string('ciudad')->toString();

        return view('onclick.nosotros.listaCentrosDeportivosWelcome', compact('centrosDeportivos', 'ciudades', 'ciudadSeleccionada'));
    }

    public function create(): View
    {
        $municipios = Municipio::with('departamento')->orderBy('nombre')->get();

        return view('admin.SuperAdmin.create', compact('municipios'));
    }

    public function store(Request $request): RedirectResponse
    {
        $validated = $request->validate([
            'nombre' => ['required', 'string', 'max:255'],
            'direccion' => ['required', 'string', 'max:255', 'unique:centro_deportivos,direccion'],
            'telefono' => ['required', 'string', 'max:30'],
            'numero_canchas' => ['required', 'integer', 'min:1'],
            'municipio_id' => ['required', 'integer', 'exists:municipios,id'],
            'descripcion' => ['nullable', 'string', 'max:1000'],
            'parqueadero' => ['required', Rule::in(['si', 'no'])],
            'imagen' => ['nullable', 'image', 'mimes:jpeg,png,jpg,gif,webp', 'max:2048'],
        ]);

        $imageName = 'estadio1.webp';
        if ($request->hasFile('imagen')) {
            $image = $request->file('imagen');
            $imageName = time().'_'.$image->getClientOriginalName();
            $image->move(public_path('img'), $imageName);
        }

        CentroDeportivo::create([
            'nombre' => $validated['nombre'],
            'direccion' => $validated['direccion'],
            'telefono' => $validated['telefono'],
            'numero_canchas' => $validated['numero_canchas'],
            'municipio_id' => $validated['municipio_id'],
            'descripcion' => $validated['descripcion'] ?? '',
            'parqueadero' => $validated['parqueadero'],
            'imagen' => $imageName,
            'activo' => true,
        ]);

        return redirect()
            ->route('centroDeportivo.listar')
            ->with('success', 'Centro deportivo creado con éxito.');
    }

    public function edit(string $id): View
    {
        $centroDeportivo = CentroDeportivo::findOrFail($id);
        $municipios = Municipio::with('departamento')->orderBy('nombre')->get();

        return view('admin.SuperAdmin.edit', compact('centroDeportivo', 'municipios'));
    }

    public function update(Request $request, string $id): RedirectResponse
    {
        $centroDeportivo = CentroDeportivo::findOrFail($id);

        $validated = $request->validate([
            'nombre' => ['required', 'string', 'max:255'],
            'direccion' => [
                'required',
                'string',
                'max:255',
                Rule::unique('centro_deportivos', 'direccion')->ignore($centroDeportivo->id),
            ],
            'telefono' => ['required', 'string', 'max:30'],
            'numero_canchas' => ['required', 'integer', 'min:1'],
            'municipio_id' => ['required', 'integer', 'exists:municipios,id'],
            'descripcion' => ['nullable', 'string', 'max:1000'],
            'parqueadero' => ['required', Rule::in(['si', 'no'])],
            'activo' => ['nullable', 'boolean'],
            'imagen' => ['nullable', 'image', 'mimes:jpeg,png,jpg,gif,webp', 'max:2048'],
        ]);

        $data = [
            'nombre' => $validated['nombre'],
            'direccion' => $validated['direccion'],
            'telefono' => $validated['telefono'],
            'numero_canchas' => $validated['numero_canchas'],
            'municipio_id' => $validated['municipio_id'],
            'descripcion' => $validated['descripcion'] ?? '',
            'parqueadero' => $validated['parqueadero'],
            'activo' => $request->boolean('activo', $centroDeportivo->activo),
        ];

        if ($request->hasFile('imagen')) {
            $image = $request->file('imagen');
            $imageName = time().'_'.$image->getClientOriginalName();
            $image->move(public_path('img'), $imageName);
            $data['imagen'] = $imageName;
        }

        $centroDeportivo->update($data);

        return redirect()
            ->route('centroDeportivo.listar')
            ->with('success', 'Centro deportivo actualizado con éxito.');
    }

    public function toggleEstado(string $id): RedirectResponse
    {
        $centroDeportivo = CentroDeportivo::findOrFail($id);
        $centroDeportivo->forceFill(['activo' => ! $centroDeportivo->activo])->save();

        $estadoTexto = $centroDeportivo->activo ? 'activada' : 'desactivada';

        return redirect()
            ->route('centroDeportivo.listar')
            ->with('success', "La sede {$centroDeportivo->nombre} fue {$estadoTexto}.");
    }

    public function destroy(string $id): RedirectResponse
    {
        $centroDeportivo = CentroDeportivo::findOrFail($id);
        $result = $this->catalogManagementService->removeCentro($centroDeportivo);

        $flashKey = $result['action'] === 'deleted' ? 'success' : 'warning';

        return redirect()
            ->route('centroDeportivo.listar')
            ->with($flashKey, $result['message']);
    }

    private function filterPublicSedes(Request $request)
    {
        $query = CentroDeportivo::with('municipio.departamento')
            ->where('activo', true)
            ->orderBy('nombre');

        if ($request->filled('ciudad')) {
            $ciudad = $request->string('ciudad')->toString();
            $query->whereHas('municipio', fn ($q) => $q->where('nombre', $ciudad));
        }

        return $query->get();
    }

    private function getAvailableCities()
    {
        return Municipio::whereHas('centroDeportivo', fn ($q) => $q->where('activo', true))
            ->orderBy('nombre')
            ->pluck('nombre')
            ->unique()
            ->values();
    }
}
