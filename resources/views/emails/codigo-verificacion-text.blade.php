Hola {{ $user->name }} {{ $user->apellido }},

@if ($type === \App\Models\VerificationCode::TYPE_PASSWORD_RESET)
Recibimos una solicitud para restablecer la contraseña de tu cuenta en Onclick.
@else
Para completar tu inicio de sesión seguro (2FA) en Onclick, ingresa el siguiente código:
@endif

Código de verificación: {{ $code }}

Este código tiene una vigencia de {{ $expiresMinutes }} minutos y es de un solo uso.
Si no realizaste esta solicitud, puedes ignorar este mensaje.
