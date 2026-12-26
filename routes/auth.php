<?php

use App\Http\Controllers\Auth\AuthenticatedSessionController;
use App\Http\Controllers\Auth\ConfirmablePasswordController;
use App\Http\Controllers\Auth\EmailVerificationNotificationController;
use App\Http\Controllers\Auth\EmailVerificationPromptController;
use App\Http\Controllers\Auth\PasswordController;
use App\Http\Controllers\Auth\PasswordResetCodeController;
use App\Http\Controllers\Auth\RegisteredUserController;
use App\Http\Controllers\Auth\VerifyEmailController;
use Illuminate\Support\Facades\Route;

Route::middleware('guest')->group(function () {
    Route::get('register', [RegisteredUserController::class, 'create'])
        ->name('register');

    Route::post('register', [RegisteredUserController::class, 'store']);

    Route::get('login', [AuthenticatedSessionController::class, 'create'])
        ->name('login');

    Route::post('login', [AuthenticatedSessionController::class, 'store'])
        ->middleware('throttle:10,1');

    Route::get('verify-code', [AuthenticatedSessionController::class, 'showVerifyCode'])
        ->name('verify-code.form');

    Route::post('verify-code', [AuthenticatedSessionController::class, 'verifyCode'])
        ->middleware('throttle:10,1')
        ->name('verify-code.submit');

    Route::post('verify-code/resend', [AuthenticatedSessionController::class, 'resendCode'])
        ->middleware('throttle:3,1')
        ->name('verify-code.resend');

    Route::get('forgot-password', [PasswordResetCodeController::class, 'requestForm'])
        ->name('password.request');

    Route::post('forgot-password', [PasswordResetCodeController::class, 'sendCode'])
        ->middleware('throttle:6,1')
        ->name('password.email');

    Route::get('reset-password-code', [PasswordResetCodeController::class, 'resetForm'])
        ->name('password.code.form');

    Route::post('reset-password-code', [PasswordResetCodeController::class, 'resetPassword'])
        ->middleware('throttle:10,1')
        ->name('password.code.update');
});

Route::middleware('auth')->group(function () {
    Route::get('verify-email', EmailVerificationPromptController::class)
        ->name('verification.notice');

    Route::get('verify-email/{id}/{hash}', VerifyEmailController::class)
        ->middleware(['signed', 'throttle:6,1'])
        ->name('verification.verify');

    Route::post('email/verification-notification', [EmailVerificationNotificationController::class, 'store'])
        ->middleware('throttle:6,1')
        ->name('verification.send');

    Route::get('confirm-password', [ConfirmablePasswordController::class, 'show'])
        ->name('password.confirm');

    Route::post('confirm-password', [ConfirmablePasswordController::class, 'store']);

    Route::put('password', [PasswordController::class, 'update'])->name('password.update');

    Route::post('logout', [AuthenticatedSessionController::class, 'destroy'])
        ->name('logout');
});
