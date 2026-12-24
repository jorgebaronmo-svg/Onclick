<?php

namespace App\Http\Controllers\Auth;

use App\Http\Controllers\Controller;
use App\Models\User;
use App\Models\VerificationCode;
use App\Services\AuthVerificationService;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Validation\Rules\Password;
use Illuminate\View\View;

class PasswordResetCodeController extends Controller
{
    public function __construct(
        private readonly AuthVerificationService $authVerificationService
    ) {
    }

    public function requestForm(): View
    {
        return view('auth.forgot-password');
    }

    public function sendCode(Request $request): RedirectResponse
    {
        $validated = $request->validate([
            'email' => ['required', 'email'],
        ]);

        $email = strtolower(trim($validated['email']));
        $user = User::where('email', $email)->first();

        if (! $user) {
            return back()
                ->withInput()
                ->withErrors(['email' => 'No existe una cuenta registrada con ese correo electrónico.']);
        }

        $dispatch = $this->authVerificationService->generateAndSendCode(
            $user,
            VerificationCode::TYPE_PASSWORD_RESET
        );

        $request->session()->put('password_reset_email', $email);

        $flashKey = $dispatch['mail_sent'] ? 'status' : 'warning';
        $flashMsg = $dispatch['mail_sent']
            ? 'Te enviamos un código de recuperación de 6 dígitos (vigente por 10 minutos).'
            : 'Se generó el código de recuperación, pero no fue posible enviarlo por correo en este momento.';

        return redirect()->route('password.code.form')->with($flashKey, $flashMsg);
    }

    public function resetForm(Request $request): View
    {
        return view('auth.reset-password-code', [
            'email' => old('email', $request->session()->get('password_reset_email', '')),
        ]);
    }

    public function resetPassword(Request $request): RedirectResponse
    {
        $validated = $request->validate([
            'email' => ['required', 'email'],
            'code' => ['required', 'digits:6'],
            'password' => ['required', 'confirmed', Password::min(8)->mixedCase()->numbers()],
        ], [
            'code.digits' => 'El código de verificación debe tener 6 dígitos numéricos.',
            'password.min' => 'La nueva contraseña debe tener al menos 8 caracteres.',
        ]);

        $result = $this->authVerificationService->resetPasswordWithCode(
            $validated['email'],
            $validated['code'],
            $validated['password']
        );

        if (! $result['success']) {
            return back()
                ->withInput($request->only('email'))
                ->withErrors(['code' => $result['message']]);
        }

        $request->session()->forget('password_reset_email');

        return redirect()->route('login')->with('status', $result['message']);
    }
}
