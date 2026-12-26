<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\TipoPersona;
use App\Models\User;
use App\Models\VerificationCode;
use App\Services\AuthVerificationService;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash;
use Illuminate\Validation\Rules\Password;

class ApiAuthController extends Controller
{
    public function __construct(
        private readonly AuthVerificationService $authVerificationService
    ) {
    }

    public function register(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'name' => ['required', 'string', 'max:255'],
            'senombre' => ['nullable', 'string', 'max:255'],
            'apellido' => ['required', 'string', 'max:255'],
            'seapellido' => ['nullable', 'string', 'max:255'],
            'telefono' => ['required', 'string', 'max:30'],
            'direccion' => ['required', 'string', 'max:255'],
            'municipio_id' => ['required', 'integer', 'exists:municipios,id'],
            'email' => ['required', 'string', 'lowercase', 'email', 'max:255', 'unique:users,email'],
            'password' => ['required', 'confirmed', Password::min(8)->mixedCase()->numbers()],
        ]);

        // Blindaje ISO 27001: todo registro público nace estrictamente con rol Usuario.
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

        $user->load('tipoPersona');

        return response()->json([
            'message' => 'Usuario registrado exitosamente.',
            'user' => $this->formatUser($user),
        ], 201);
    }

    public function login(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'email' => ['required', 'email'],
            'password' => ['required', 'string'],
        ]);

        $user = $this->authVerificationService->validateCredentials(
            $validated['email'],
            $validated['password']
        );

        if (! $user) {
            return response()->json([
                'message' => 'Las credenciales son incorrectas o la cuenta está desactivada.',
            ], 401);
        }

        $dispatch = $this->authVerificationService->generateAndSendCode(
            $user,
            VerificationCode::TYPE_LOGIN_2FA
        );

        return response()->json([
            'requires_2fa' => true,
            'message' => $dispatch['mail_sent']
                ? 'Código de verificación de 6 dígitos enviado al correo electrónico.'
                : 'No pudimos confirmar el envío del código por correo en este momento; intenta reenviarlo.',
            'mail_sent' => $dispatch['mail_sent'],
            'email' => $user->email,
            'expires_in_minutes' => AuthVerificationService::CODE_TTL_MINUTES,
        ]);
    }

    public function verify2fa(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'email' => ['required', 'email'],
            'code' => ['required', 'digits:6'],
            'device_name' => ['nullable', 'string', 'max:100'],
        ]);

        $user = User::with('tipoPersona')
            ->where('email', strtolower(trim($validated['email'])))
            ->first();

        if (! $user || ! $user->activo) {
            return response()->json([
                'message' => 'Usuario no encontrado o cuenta desactivada.',
            ], 401);
        }

        $isValid = $this->authVerificationService->verifyCode(
            $user,
            $validated['code'],
            VerificationCode::TYPE_LOGIN_2FA
        );

        if (! $isValid) {
            return response()->json([
                'message' => 'El código 2FA es incorrecto, expiró o ya fue usado.',
            ], 422);
        }

        $deviceName = $validated['device_name'] ?? 'api-client';
        $token = $user->createToken($deviceName)->plainTextToken;

        return response()->json([
            'message' => 'Autenticación completada.',
            'token' => $token,
            'token_type' => 'Bearer',
            'role' => $user->getRoleName(),
            'user' => $this->formatUser($user),
        ]);
    }

    public function resend2fa(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'email' => ['required', 'email'],
        ]);

        $user = User::where('email', strtolower(trim($validated['email'])))->first();

        if (! $user || ! $user->activo) {
            return response()->json([
                'message' => 'Si el correo corresponde a una cuenta activa, enviaremos un nuevo código.',
                'mail_sent' => false,
                'expires_in_minutes' => AuthVerificationService::CODE_TTL_MINUTES,
            ]);
        }

        $cooldown = $this->authVerificationService->getRemainingResendCooldownSeconds(
            $user,
            VerificationCode::TYPE_LOGIN_2FA
        );
        if ($cooldown > 0) {
            return response()->json([
                'message' => "Espera {$cooldown} segundos antes de solicitar otro código para no invalidar el anterior.",
                'mail_sent' => false,
                'retry_after_seconds' => $cooldown,
            ], 429);
        }

        $dispatch = $this->authVerificationService->generateAndSendCode(
            $user,
            VerificationCode::TYPE_LOGIN_2FA
        );

        return response()->json([
            'message' => $dispatch['mail_sent']
                ? 'Se envió un nuevo código de 6 dígitos a tu correo electrónico.'
                : 'No pudimos confirmar el envío del nuevo código en este momento; revisa si recibiste el anterior o intenta más tarde.',
            'mail_sent' => $dispatch['mail_sent'],
            'expires_in_minutes' => AuthVerificationService::CODE_TTL_MINUTES,
        ]);
    }

    public function forgotPassword(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'email' => ['required', 'email'],
        ]);

        $user = User::where('email', strtolower(trim($validated['email'])))->first();

        if (! $user) {
            return response()->json([
                'message' => 'No existe un usuario registrado con ese correo electrónico.',
            ], 404);
        }

        $dispatch = $this->authVerificationService->generateAndSendCode(
            $user,
            VerificationCode::TYPE_PASSWORD_RESET
        );

        return response()->json([
            'message' => $dispatch['mail_sent']
                ? 'Código de recuperación enviado al correo electrónico.'
                : 'No pudimos confirmar el envío del código de recuperación en este momento; intenta nuevamente más tarde.',
            'mail_sent' => $dispatch['mail_sent'],
            'expires_in_minutes' => AuthVerificationService::CODE_TTL_MINUTES,
        ]);
    }

    public function resetPasswordCode(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'email' => ['required', 'email'],
            'code' => ['required', 'digits:6'],
            'password' => ['required', 'confirmed', Password::min(8)->mixedCase()->numbers()],
        ]);

        $result = $this->authVerificationService->resetPasswordWithCode(
            $validated['email'],
            $validated['code'],
            $validated['password']
        );

        if (! $result['success']) {
            return response()->json(['message' => $result['message']], 422);
        }

        return response()->json(['message' => $result['message']]);
    }

    public function logout(Request $request): JsonResponse
    {
        $request->user()?->currentAccessToken()?->delete();

        return response()->json(['message' => 'Sesión cerrada correctamente.']);
    }

    public function me(Request $request): JsonResponse
    {
        $user = $request->user()->load('tipoPersona', 'municipio.departamento');

        return response()->json(['user' => $this->formatUser($user)]);
    }

    private function formatUser(User $user): array
    {
        return [
            'id' => $user->id,
            'name' => $user->name,
            'senombre' => $user->senombre,
            'apellido' => $user->apellido,
            'seapellido' => $user->seapellido,
            'telefono' => $user->telefono,
            'direccion' => $user->direccion,
            'email' => $user->email,
            'municipio_id' => $user->municipio_id,
            'role' => $user->getRoleName(),
            'activo' => (bool) $user->activo,
        ];
    }
}
