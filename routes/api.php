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
Route::get('/municipios', [ApiCatalogController::class, 'municipios']);
Route::post('/register', [ApiAuthController::class, 'register'])->middleware('throttle:10,1');
Route::post('/login', [ApiAuthController::class, 'login'])->middleware('throttle:10,1');
Route::post('/verify-2fa', [ApiAuthController::class, 'verify2fa'])->middleware('throttle:10,1');
Route::post('/verify-2fa/resend', [ApiAuthController::class, 'resend2fa'])->middleware('throttle:3,1');
Route::post('/forgot-password', [ApiAuthController::class, 'forgotPassword'])->middleware('throttle:6,1');
Route::post('/reset-password-code', [ApiAuthController::class, 'resetPasswordCode'])->middleware('throttle:10,1');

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
        Route::get('/dashboard/stats', [ApiAdminController::class, 'dashboardStats']);

        Route::post('/centros-deportivos', [ApiAdminController::class, 'storeCentro']);
        Route::put('/centros-deportivos/{id}', [ApiAdminController::class, 'updateCentro']);
        Route::patch('/centros-deportivos/{id}/estado', [ApiAdminController::class, 'toggleCentroEstado']);
        Route::delete('/centros-deportivos/{id}', [ApiAdminController::class, 'destroyCentro']);

        Route::post('/canchas', [ApiAdminController::class, 'storeCancha']);
        Route::put('/canchas/{id}', [ApiAdminController::class, 'updateCancha']);
        Route::patch('/canchas/{id}/estado', [ApiAdminController::class, 'toggleCanchaEstado']);
        Route::delete('/canchas/{id}', [ApiAdminController::class, 'destroyCancha']);

        Route::get('/usuarios', [ApiAdminController::class, 'usuarios']);
        Route::patch('/usuarios/{id}/rol', [ApiAdminController::class, 'updateUsuarioRol']);

        Route::patch('/pagos/{id}', [ApiAdminController::class, 'updatePago']);
    });
