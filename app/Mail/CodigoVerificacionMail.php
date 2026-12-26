<?php

namespace App\Mail;

use App\Models\User;
use App\Models\VerificationCode;
use Illuminate\Bus\Queueable;
use Illuminate\Mail\Mailable;
use Illuminate\Mail\Mailables\Content;
use Illuminate\Mail\Mailables\Envelope;
use Illuminate\Queue\SerializesModels;

class CodigoVerificacionMail extends Mailable
{
    use Queueable, SerializesModels;

    public function __construct(
        public readonly User $user,
        public readonly string $code,
        public readonly string $type,
        public readonly int $expiresMinutes = 10,
    ) {
    }

    public function envelope(): Envelope
    {
        $subject = $this->type === VerificationCode::TYPE_PASSWORD_RESET
            ? 'Onclick - Código para restablecer tu contraseña'
            : 'Onclick - Código de verificación de inicio de sesión (2FA)';

        return new Envelope(subject: $subject);
    }

    public function content(): Content
    {
        return new Content(
            view: 'emails.codigo-verificacion',
            text: 'emails.codigo-verificacion-text',
        );
    }
}
