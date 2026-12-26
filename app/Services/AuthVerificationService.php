<?php

namespace App\Services;

use App\Mail\CodigoVerificacionMail;
use App\Models\User;
use App\Models\VerificationCode;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Facades\Mail;

class AuthVerificationService
{
    public const CODE_TTL_MINUTES = 10;
    public const RESEND_COOLDOWN_SECONDS = 60;

    public function validateCredentials(string $email, string $password): ?User
    {
        $user = User::with('tipoPersona')
            ->where('email', strtolower(trim($email)))
            ->first();

        if (! $user || ! $user->activo || ! Hash::check($password, $user->password)) {
            return null;
        }

        return $user;
    }

    /**
     * Segundos restantes antes de permitir otro reenvío OTP para evitar que clics repetidos invaliden el código en tránsito.
     */
    public function getRemainingResendCooldownSeconds(User $user, string $type, int $cooldownSeconds = self::RESEND_COOLDOWN_SECONDS): int
    {
        $latest = VerificationCode::where('user_id', $user->id)
            ->where('type', $type)
            ->latest('id')
            ->first();

        if (! $latest || ! $latest->created_at) {
            return 0;
        }

        $elapsed = max(0, (int) $latest->created_at->diffInSeconds(now(), false));

        return max(0, $cooldownSeconds - $elapsed);
    }

    /**
     * Genera un código OTP de 6 dígitos (vigencia 10 min) y lo envía de forma síncrona por el mailer por defecto.
     * Solo invalida códigos anteriores si el nuevo envío fue confirmado por el mailer.
     *
     * @return array{verification: VerificationCode, mail_sent: bool, mail_error: ?string}
     */
    public function generateAndSendCode(User $user, string $type): array
    {
        $code = str_pad((string) random_int(0, 999999), 6, '0', STR_PAD_LEFT);
        $recipient = strtolower(trim($user->email));
        $mailer = (string) config('mail.default', 'log');

        $mailSent = true;
        $mailError = null;

        try {
            Mail::to($recipient)->send(
                new CodigoVerificacionMail($user, $code, $type, self::CODE_TTL_MINUTES)
            );
            Log::info('Código OTP enviado.', [
                'user_id' => $user->id,
                'type' => $type,
                'mailer' => $mailer,
            ]);
        } catch (\Throwable $exception) {
            $mailSent = false;
            $mailError = 'No pudimos enviar el código de verificación en este momento. Intenta nuevamente.';
            Log::error('Fallo al enviar código OTP.', [
                'user_id' => $user->id,
                'type' => $type,
                'mailer' => $mailer,
                'reason' => $this->sanitizeErrorMessage($exception->getMessage(), $code),
            ]);
        }

        $verification = DB::transaction(function () use ($user, $type, $code, $mailSent): VerificationCode {
            if ($mailSent) {
                VerificationCode::where('user_id', $user->id)
                    ->where('type', $type)
                    ->where('used', false)
                    ->update(['used' => true]);
            }

            return VerificationCode::create([
                'user_id' => $user->id,
                'code' => $code,
                'type' => $type,
                'expires_at' => now()->addMinutes(self::CODE_TTL_MINUTES),
                'used' => ! $mailSent,
            ]);
        });

        return [
            'verification' => $verification,
            'mail_sent' => $mailSent,
            'mail_error' => $mailError,
        ];
    }

    public function verifyCode(User $user, string $code, string $type): bool
    {
        return DB::transaction(function () use ($user, $code, $type): bool {
            $record = VerificationCode::where('user_id', $user->id)
                ->where('type', $type)
                ->where('code', trim($code))
                ->where('used', false)
                ->latest('id')
                ->lockForUpdate()
                ->first();

            if (! $record || ! $record->isValid()) {
                return false;
            }

            $record->forceFill(['used' => true])->save();

            return true;
        });
    }

    /**
     * @return array{success: bool, message: string}
     */
    public function resetPasswordWithCode(string $email, string $code, string $newPassword): array
    {
        $user = User::where('email', strtolower(trim($email)))->first();

        if (! $user || ! $user->activo) {
            return [
                'success' => false,
                'message' => 'El código de verificación es inválido o ha expirado.',
            ];
        }

        if (! $this->verifyCode($user, $code, VerificationCode::TYPE_PASSWORD_RESET)) {
            return [
                'success' => false,
                'message' => 'El código de verificación es inválido o ha expirado.',
            ];
        }

        $user->forceFill([
            'password' => Hash::make($newPassword),
        ])->save();

        return [
            'success' => true,
            'message' => 'Contraseña actualizada correctamente. Ya puedes iniciar sesión.',
        ];
    }

    private function sanitizeErrorMessage(string $message, string $otpCode): string
    {
        $gasSecret = (string) config('mail.mailers.gas.secret', '');
        $sanitized = str_replace($otpCode, '[REDACTED]', $message);

        if ($gasSecret !== '') {
            $sanitized = str_replace($gasSecret, '[REDACTED]', $sanitized);
        }

        return $sanitized;
    }
}
