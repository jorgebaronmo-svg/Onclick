<?php

namespace App\Mail\Transport;

use Illuminate\Support\Facades\Http;
use Symfony\Component\Mailer\Exception\TransportException;
use Symfony\Component\Mailer\SentMessage;
use Symfony\Component\Mailer\Transport\AbstractTransport;
use Symfony\Component\Mime\Address;
use Symfony\Component\Mime\Message;
use Symfony\Component\Mime\MessageConverter;
use Throwable;

/**
 * Transporte Symfony/Laravel para enviar correos vía Web App de Google Apps Script (HTTPS).
 */
class GasTransport extends AbstractTransport
{
    public function __construct(
        private readonly string $url,
        private readonly string $secret,
        private readonly string $defaultSenderName = 'Onclick',
    ) {
        parent::__construct();
    }

    public function __toString(): string
    {
        return 'gas';
    }

    protected function doSend(SentMessage $message): void
    {
        $url = trim($this->url);
        $secret = trim($this->secret);

        if ($url === '' || $secret === '') {
            throw new TransportException(
                'Falta configurar GAS_MAIL_URL o GAS_MAIL_SECRET para el mailer gas.'
            );
        }

        $original = $message->getOriginalMessage();
        if (! $original instanceof Message) {
            throw new TransportException('El mensaje original no es una instancia válida de Symfony Mime Message.');
        }

        $email = MessageConverter::toEmail($original);
        $recipients = $this->resolveRecipients($message, $email);
        if ($recipients === []) {
            throw new TransportException('El correo no contiene destinatarios válidos.');
        }

        $senderName = $this->resolveSenderName($email);
        $subject = (string) ($email->getSubject() ?? '');
        $html = (string) ($email->getHtmlBody() ?? '');
        $text = (string) ($email->getTextBody() ?? '');

        foreach ($recipients as $recipientEmail) {
            $this->dispatchSingleRecipient($url, $secret, [
                'secret' => $secret,
                'to' => $recipientEmail,
                'subject' => $subject,
                'html' => $html,
                'text' => $text,
                'sender_name' => $senderName,
            ]);
        }
    }

    /**
     * @param  array<string, string>  $payload
     */
    private function dispatchSingleRecipient(string $url, string $secret, array $payload): void
    {
        $curlOptions = [];
        if (PHP_OS_FAMILY === 'Windows' && defined('CURLOPT_SSL_OPTIONS') && defined('CURLSSLOPT_NATIVE_CA')) {
            $curlOptions[CURLOPT_SSL_OPTIONS] = CURLSSLOPT_NATIVE_CA;
        }

        try {
            $pending = Http::asJson()
                ->acceptJson()
                ->timeout(30);

            if ($curlOptions !== []) {
                $pending = $pending->withOptions(['curl' => $curlOptions]);
            }

            $response = $pending->post($url, $payload);
        } catch (Throwable $exception) {
            throw new TransportException(
                'No se pudo conectar con Google Apps Script: ' . $this->sanitize($exception->getMessage(), $secret),
                0,
                $exception
            );
        }

        if (! $response->successful()) {
            $contentType = trim((string) $response->header('Content-Type'));
            $suffix = $contentType !== '' ? " (Content-Type: {$contentType})" : '';
            throw new TransportException(
                sprintf('Google Apps Script respondió con estado HTTP %d%s.', $response->status(), $suffix)
            );
        }

        $decoded = json_decode($response->body(), true);
        if (json_last_error() !== JSON_ERROR_NONE || ! is_array($decoded)) {
            $contentType = trim((string) $response->header('Content-Type'));
            $hint = str_contains(strtolower($contentType), 'html')
                ? ' (se recibió HTML; revisa permisos públicos de la Web App o sesión de Google)'
                : ($contentType !== '' ? " (Content-Type: {$contentType})" : '');
            throw new TransportException(
                'La respuesta de Google Apps Script no es un JSON válido'.$hint.'.'
            );
        }

        if (($decoded['ok'] ?? null) !== true) {
            $errorDetail = trim((string) ($decoded['error'] ?? 'Error reportado por Google Apps Script.'));
            throw new TransportException(
                'Google Apps Script rechazó el envío: ' . $this->sanitize($errorDetail, $secret)
            );
        }
    }

    /**
     * @return array<int, string>
     */
    private function resolveRecipients(SentMessage $message, \Symfony\Component\Mime\Email $email): array
    {
        $addresses = $message->getEnvelope()->getRecipients();
        if ($addresses === []) {
            $addresses = $email->getTo();
        }

        $emails = array_map(
            static fn (Address $address): string => strtolower(trim($address->getAddress())),
            $addresses
        );

        return array_values(array_unique(array_filter($emails, static fn (string $addr): bool => $addr !== '')));
    }

    private function resolveSenderName(\Symfony\Component\Mime\Email $email): string
    {
        $fromAddresses = $email->getFrom();
        if ($fromAddresses !== []) {
            $name = trim($fromAddresses[0]->getName());
            if ($name !== '') {
                return $name;
            }
        }

        $fallback = trim($this->defaultSenderName);

        return $fallback !== '' ? $fallback : 'Onclick';
    }

    private function sanitize(string $text, string $secret): string
    {
        return $secret !== '' ? str_replace($secret, '[REDACTED]', $text) : $text;
    }
}
