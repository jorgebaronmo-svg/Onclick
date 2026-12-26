<?php

namespace App\Providers;

use App\Mail\Transport\GasTransport;
use Illuminate\Support\Facades\Mail;
use Illuminate\Support\Facades\URL;
use Illuminate\Support\ServiceProvider;

class AppServiceProvider extends ServiceProvider
{
    /**
     * Register any application services.
     */
    public function register(): void
    {
        //
    }

    /**
     * Bootstrap any application services.
     */
    public function boot(): void
    {
        if ($this->app->environment('production')) {
            URL::forceScheme('https');
        }

        Mail::extend('gas', function (array $config = []): GasTransport {
            return new GasTransport(
                url: (string) ($config['endpoint'] ?? config('mail.mailers.gas.endpoint', '')),
                secret: (string) ($config['secret'] ?? config('mail.mailers.gas.secret', '')),
                defaultSenderName: (string) config('mail.from.name', 'Onclick'),
            );
        });
    }
}
