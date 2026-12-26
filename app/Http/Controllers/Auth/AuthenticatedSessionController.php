<?php

namespace App\Http\Controllers\Auth;

use App\Http\Controllers\Controller;
use App\Models\User;
use App\Models\VerificationCode;
use App\Services\AuthVerificationService;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Auth;
use Illuminate\View\View;

class AuthenticatedSessionController extends Controller
{
    public function __construct(
        private readonly AuthVerificationService $authVerificationService
    ) {
    }

    public function create(): View
    {
        return view('auth.login');
    }

    /**
     * Paso 1 de Login: valida credenciales, genera y envía código 2FA sin autenticar aún la sesión.
     */
    public function store(Request $request): RedirectResponse
    {
        $credentials = $request->validate([
            'email' => ['required', 'email'],
            'password' => ['required', 'string'],
        ]);

        $user = $this->authVerificationService->validateCredentials(
            $credentials['email'],
            $credentials['password']
        );

        if (! $user) {
            return back()
                ->withInput($request->only('email'))
                ->withErrors(['email' => 'Las credenciales ingresadas son incorrectas o la cuenta está desactivada.']);
        }

        $request->session()->put([
            '2fa_user_id' => $user->id,
            '2fa_remember' => $request->boolean('remember'),
        ]);

        $dispatch = $this->authVerificationService->generateAndSendCode(
            $user,
            VerificationCode::TYPE_LOGIN_2FA
        );

        $flashKey = $dispatch['mail_sent'] ? 'status' : 'warning';
        $flashMsg = $dispatch['mail_sent']
            ? 'Enviamos un código de verificación de 6 dígitos a tu correo.'
            : 'No pudimos confirmar el envío del código a tu correo; intenta reenviarlo en unos momentos.';

        return redirect()->route('verify-code.form')->with($flashKey, $flashMsg);
    }

    /**
     * Vista de ingreso del código 2FA.
     */
    public function showVerifyCode(Request $request): View|RedirectResponse
    {
        $userId = $request->session()->get('2fa_user_id');
        if (! $userId) {
            return redirect()->route('login')->withErrors([
                'email' => 'Primero inicia sesión con tu correo y contraseña.',
            ]);
        }

        $user = User::find($userId);
        if (! $user) {
            $request->session()->forget(['2fa_user_id', '2fa_remember']);

            return redirect()->route('login');
        }

        return view('auth.verify-code', [
            'maskedEmail' => $this->maskEmail($user->email),
        ]);
    }

    /**
     * Paso 2 de Login: verifica el código de 6 dígitos, inicia sesión y redirige según rol.
     */
    public function verifyCode(Request $request): RedirectResponse
    {
        $request->validate([
            'code' => ['required', 'digits:6'],
        ], [
            'code.digits' => 'El código debe contener exactamente 6 dígitos numéricos.',
        ]);

        $userId = $request->session()->get('2fa_user_id');
        $user = $userId ? User::with('tipoPersona')->find($userId) : null;

        if (! $user) {
            $request->session()->forget(['2fa_user_id', '2fa_remember']);

            return redirect()->route('login')->withErrors([
                'email' => 'Tu sesión temporal expiró. Ingresa nuevamente.',
            ]);
        }

        $verified = $this->authVerificationService->verifyCode(
            $user,
            $request->string('code')->toString(),
            VerificationCode::TYPE_LOGIN_2FA
        );

        if (! $verified) {
            return back()->withErrors([
                'code' => 'El código es incorrecto, ya fue utilizado o expiró.',
            ]);
        }

        $remember = (bool) $request->session()->pull('2fa_remember', false);
        $request->session()->forget('2fa_user_id');

        Auth::login($user, $remember);
        $request->session()->regenerate();

        return $user->isAdministrador()
            ? redirect()->route('admin.dashboard')
            : redirect()->route('home');
    }

    /**
     * Reenvía un nuevo código 2FA al correo del usuario en proceso de autenticación.
     */
    public function resendCode(Request $request): RedirectResponse
    {
        $userId = $request->session()->get('2fa_user_id');
        $user = $userId ? User::find($userId) : null;

        if (! $user) {
            return redirect()->route('login');
        }

        $cooldown = $this->authVerificationService->getRemainingResendCooldownSeconds(
            $user,
            VerificationCode::TYPE_LOGIN_2FA
        );
        if ($cooldown > 0) {
            return back()->with(
                'warning',
                "Espera {$cooldown} segundos antes de solicitar otro código para no invalidar el anterior."
            );
        }

        $dispatch = $this->authVerificationService->generateAndSendCode(
            $user,
            VerificationCode::TYPE_LOGIN_2FA
        );

        return $dispatch['mail_sent']
            ? back()->with('status', 'Se envió un nuevo código de 6 dígitos a tu correo.')
            : back()->with('warning', 'No pudimos confirmar el envío del nuevo código en este momento. Revisa si ya recibiste el anterior o intenta más tarde.');
    }

    public function destroy(Request $request): RedirectResponse
    {
        Auth::guard('web')->logout();

        $request->session()->invalidate();
        $request->session()->regenerateToken();

        return redirect()->route('homes');
    }

    private function maskEmail(string $email): string
    {
        [$name, $domain] = array_pad(explode('@', $email, 2), 2, '');
        $visible = mb_substr($name, 0, min(2, mb_strlen($name)));

        return "{$visible}***@{$domain}";
    }
}
