<?php

use App\Http\Controllers\Api\ApiAdminController;
use App\Http\Controllers\Api\ApiAuthController;
use App\Http\Controllers\Api\ApiCatalogController;
use App\Http\Controllers\Api\ApiReservaController;
use Illuminate\Support\Facades\Route;

Route::get('/health', function () {
    return response()->json([
        'status' => 'ok',
        'app' => 'Onclick API',
        'version' => '1.0',
        'timestamp' => now()->toIso8601String(),
    ]);
});

// Endpoints públicos
Route::post('/register', [ApiAuthController::class, 'register']);
Route::post('/login', [ApiAuthController::class, 'login']);
Route::post('/verify-2fa', [ApiAuthController::class, 'verify2fa']);
Route::post('/forgot-password', [ApiAuthController::class, 'forgotPassword']);
Route::post('/reset-password-code', [ApiAuthController::class, 'resetPasswordCode']);

// Endpoints protegidos (Usuario y Administrador)
Route::middleware('auth:sanctum')->group(function () {
    Route::post('/logout', [ApiAuthController::class, 'logout']);
    Route::get('/user', [ApiAuthController::class, 'me']);
    Route::get('/me', [ApiAuthController::class, 'me']);

    Route::get('/centros-deportivos', [ApiCatalogController::class, 'centrosDeportivos']);
    Route::get('/canchas', [ApiCatalogController::class, 'canchas']);
    Route::get('/canchas/{id}/disponibilidad', [ApiCatalogController::class, 'disponibilidad']);

    Route::get('/reservas', [ApiReservaController::class, 'index']);
    Route::post('/reservas', [ApiReservaController::class, 'store']);
    Route::patch('/reservas/{id}/cancelar', [ApiReservaController::class, 'cancel']);
});

// Endpoints exclusivos de Administrador
Route::middleware(['auth:sanctum', 'role:Administrador'])
    ->prefix('admin')
    ->group(function () {
        Route::post('/centros-deportivos', [ApiAdminController::class, 'storeCentro']);
        Route::put('/centros-deportivos/{id}', [ApiAdminController::class, 'updateCentro']);

        Route::post('/canchas', [ApiAdminController::class, 'storeCancha']);
        Route::put('/canchas/{id}', [ApiAdminController::class, 'updateCancha']);

        Route::get('/usuarios', [ApiAdminController::class, 'usuarios']);
        Route::patch('/usuarios/{id}/rol', [ApiAdminController::class, 'updateUsuarioRol']);

        Route::patch('/pagos/{id}', [ApiAdminController::class, 'updatePago']);
    });
