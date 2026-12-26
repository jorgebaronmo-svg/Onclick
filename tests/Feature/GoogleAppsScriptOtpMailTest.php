<?php

namespace Tests\Feature;

use App\Models\User;
use App\Models\VerificationCode;
use App\Services\AuthVerificationService;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Http\Client\Request;
use Illuminate\Log\Events\MessageLogged;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Facades\Mail;
use Symfony\Component\Mailer\Exception\TransportException;
use Tests\TestCase;

class GoogleAppsScriptOtpMailTest extends TestCase
{
    use RefreshDatabase;

    private function createTestUser(): User
    {
        $roleId = DB::table('tipo_personas')->insertGetId([
            'tipo_persona' => User::ROLE_USUARIO,
            'created_at' => now(),
            'updated_at' => now(),
        ]);

        return User::factory()->create([
            'name' => 'Jorge',
            'apellido' => 'Barón',
            'telefono' => '3001234567',
            'direccion' => 'Calle 10 # 20-30',
            'email' => 'jugador@onclick.test',
            'tipo_persona_id' => $roleId,
            'activo' => true,
        ]);
    }

    private function configureGasMailer(string $url, string $secret, string $senderName = 'Onclick'): void
    {
        config([
            'mail.default' => 'gas',
            'mail.from.address' => 'no-reply@onclick.test',
            'mail.from.name' => $senderName,
            'mail.mailers.gas.endpoint' => $url,
            'mail.mailers.gas.secret' => $secret,
        ]);

        Mail::purge('gas');
    }

    public function test_otp_is_sent_correctly_via_gas_mail_transport(): void
    {
        $gasUrl = 'https://script.google.com/macros/s/fake-deployment-id/exec';
        $gasSecret = 'gas-secret-token-123';

        $this->configureGasMailer($gasUrl, $gasSecret, 'Onclick');

        Http::fake([
            $gasUrl => Http::response(['ok' => true], 200),
        ]);

        $user = $this->createTestUser();
        $service = app(AuthVerificationService::class);

        $result = $service->generateAndSendCode($user, VerificationCode::TYPE_LOGIN_2FA);
        $otpCode = $result['verification']->code;

        $this->assertTrue($result['mail_sent']);
        $this->assertNull($result['mail_error']);
        $this->assertMatchesRegularExpression('/^\d{6}$/', $otpCode);

        Http::assertSentCount(1);
        Http::assertSent(function (Request $request) use ($gasUrl, $gasSecret, $user, $otpCode): bool {
            $body = $request->data();

            return $request->method() === 'POST'
                && $request->url() === $gasUrl
                && str_contains(implode(',', $request->header('Content-Type')), 'application/json')
                && array_keys($body) === ['secret', 'to', 'subject', 'html', 'text', 'sender_name']
                && $body['secret'] === $gasSecret
                && is_string($body['to']) && $body['to'] === $user->email
                && is_string($body['subject']) && $body['subject'] !== ''
                && str_contains($body['html'], $otpCode)
                && str_contains($body['text'], $otpCode)
                && $body['sender_name'] === 'Onclick';
        });

        $this->assertTrue($service->verifyCode($user, $otpCode, VerificationCode::TYPE_LOGIN_2FA));
    }

    public function test_gas_transport_sends_one_post_per_recipient_without_retries(): void
    {
        $gasUrl = 'https://script.google.com/macros/s/fake-deployment-id/exec';
        $gasSecret = 'gas-secret-multi';

        $this->configureGasMailer($gasUrl, $gasSecret, 'Onclick');

        Http::fake([
            $gasUrl => Http::response(['ok' => true], 200),
        ]);

        Mail::raw('Mensaje de prueba', function ($message): void {
            $message->to(['uno@onclick.test', 'dos@onclick.test'])
                ->subject('Prueba múltiple');
        });

        Http::assertSentCount(2);
    }

    public function test_gas_transport_handles_ok_false_and_never_logs_otp_or_secret(): void
    {
        $gasUrl = 'https://script.google.com/macros/s/fake-deployment-id/exec';
        $gasSecret = 'super-secret-gas-key-999';

        $this->configureGasMailer($gasUrl, $gasSecret, 'Onclick');

        $capturedLogs = [];
        Log::listen(function (MessageLogged $event) use (&$capturedLogs): void {
            $capturedLogs[] = [
                'level' => $event->level,
                'message' => $event->message,
                'context' => $event->context,
            ];
        });

        Http::fake([
            $gasUrl => Http::response([
                'ok' => false,
                'error' => 'No autorizado ' . $gasSecret,
            ], 200),
        ]);

        $user = $this->createTestUser();
        $service = app(AuthVerificationService::class);

        $result = $service->generateAndSendCode($user, VerificationCode::TYPE_LOGIN_2FA);
        $otpCode = $result['verification']->code;

        $this->assertFalse($result['mail_sent']);
        $this->assertNotEmpty($result['mail_error']);
        Http::assertSentCount(1);

        $serializedLogs = json_encode($capturedLogs, JSON_THROW_ON_ERROR);
        $this->assertStringNotContainsString($otpCode, $serializedLogs);
        $this->assertStringNotContainsString($gasSecret, $serializedLogs);

        // Verifica además que GasTransport lanza TransportException directamente
        $this->expectException(TransportException::class);
        Mail::raw('Prueba directa', function ($message): void {
            $message->to('directo@onclick.test')->subject('Directo');
        });
    }

    public function test_gas_transport_handles_non_json_response_without_exposing_secrets(): void
    {
        $gasUrl = 'https://script.google.com/macros/s/fake-deployment-id/exec';
        $gasSecret = 'non-json-secret-key-888';

        $this->configureGasMailer($gasUrl, $gasSecret, 'Onclick');

        $capturedLogs = [];
        Log::listen(function (MessageLogged $event) use (&$capturedLogs): void {
            $capturedLogs[] = [
                'level' => $event->level,
                'message' => $event->message,
                'context' => $event->context,
            ];
        });

        Http::fake([
            $gasUrl => Http::response('<html><body>Error HTML inesperado</body></html>', 200, [
                'Content-Type' => 'text/html',
            ]),
        ]);

        $user = $this->createTestUser();
        $service = app(AuthVerificationService::class);

        $result = $service->generateAndSendCode($user, VerificationCode::TYPE_PASSWORD_RESET);
        $otpCode = $result['verification']->code;

        $this->assertFalse($result['mail_sent']);
        $this->assertNotEmpty($result['mail_error']);
        Http::assertSentCount(1);

        $serializedLogs = json_encode($capturedLogs, JSON_THROW_ON_ERROR);
        $this->assertStringNotContainsString($otpCode, $serializedLogs);
        $this->assertStringNotContainsString($gasSecret, $serializedLogs);

        $this->expectException(TransportException::class);
        Mail::raw('Prueba HTML no JSON', function ($message): void {
            $message->to('html@onclick.test')->subject('No JSON');
        });
    }
}
