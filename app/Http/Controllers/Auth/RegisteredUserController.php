<?php

namespace App\Http\Controllers\Auth;

use App\Http\Controllers\Controller;
use App\Models\Departamento;
use App\Models\TipoPersona;
use App\Models\User;
use Illuminate\Auth\Events\Registered;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash;
use Illuminate\Validation\Rules;
use Illuminate\View\View;

class RegisteredUserController extends Controller
{
    public function create(): View
    {
        $departamentos = Departamento::with([
            'municipios' => fn ($query) => $query->orderBy('nombre'),
        ])->orderBy('nombre')->get();

        $municipiosPorDepartamento = $departamentos->mapWithKeys(function (Departamento $departamento): array {
            return [
                $departamento->id => $departamento->municipios->map(fn ($municipio): array => [
                    'id' => $municipio->id,
                    'nombre' => $municipio->nombre,
                ])->values(),
            ];
        });

        return view('auth.register', compact('departamentos', 'municipiosPorDepartamento'));
    }

    /**
     * Registra siempre un usuario con rol Usuario (cliente), ignorando cualquier rol enviado en el request.
     *
     * @throws \Illuminate\Validation\ValidationException
     */
    public function store(Request $request): RedirectResponse
    {
        $validated = $request->validate([
            'name' => ['required', 'string', 'max:255'],
            'senombre' => ['nullable', 'string', 'max:255'],
            'apellido' => ['required', 'string', 'max:255'],
            'seapellido' => ['nullable', 'string', 'max:255'],
            'telefono' => ['required', 'string', 'max:255'],
            'direccion' => ['required', 'string', 'max:255'],
            'departamento_id' => ['nullable', 'integer', 'exists:departamentos,id'],
            'municipio_id' => ['required', 'integer', 'exists:municipios,id'],
            'email' => ['required', 'string', 'lowercase', 'email', 'max:255', 'unique:'.User::class],
            'password' => ['required', 'confirmed', Rules\Password::min(8)->mixedCase()->numbers()],
        ]);

        $usuarioRoleId = TipoPersona::firstOrCreate(['tipo_persona' => User::ROLE_USUARIO])->id;

        $user = User::create([
            'name' => trim($validated['name']),
            'senombre' => isset($validated['senombre']) && trim($validated['senombre']) !== '' ? trim($validated['senombre']) : null,
            'apellido' => trim($validated['apellido']),
            'seapellido' => isset($validated['seapellido']) && trim($validated['seapellido']) !== '' ? trim($validated['seapellido']) : null,
            'telefono' => trim($validated['telefono']),
            'direccion' => trim($validated['direccion']),
            'municipio_id' => $validated['municipio_id'],
            'tipo_persona_id' => $usuarioRoleId,
            'activo' => true,
            'email' => strtolower(trim($validated['email'])),
            'password' => Hash::make($validated['password']),
        ]);

        event(new Registered($user));

        return redirect()
            ->route('login')
            ->with('status', 'Registro exitoso. Inicia sesión para verificar tu identidad con código 2FA.');
    }
}
