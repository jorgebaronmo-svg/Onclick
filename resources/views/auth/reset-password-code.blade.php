<x-guest-layout>
    <div class="mb-4 text-sm text-gray-600 dark:text-gray-400">
        Ingresa el código de 6 dígitos que enviamos a tu correo junto con tu nueva contraseña
        (mínimo 8 caracteres, incluyendo mayúsculas, minúsculas y números).
    </div>

    <div class="mb-4 rounded-md bg-emerald-50 border border-emerald-200 p-3 text-xs text-emerald-900">
        Revisa también Spam o Promociones. Si reenvías, usa siempre el código más reciente.
    </div>

    <x-auth-session-status class="mb-4" :status="session('status')" />

    @if (session('warning'))
        <div class="mb-4 rounded-md bg-amber-50 border border-amber-300 p-3 text-sm text-amber-800">
            {{ session('warning') }}
        </div>
    @endif

    <form method="POST" action="{{ route('password.code.update') }}">
        @csrf

        <div>
            <x-input-label for="email" :value="__('Correo electrónico')" />
            <x-text-input id="email" class="block mt-1 w-full" type="email" name="email" :value="$email" required />
            <x-input-error :messages="$errors->get('email')" class="mt-2" />
        </div>

        <div class="mt-4">
            <x-input-label for="code" :value="__('Código recibido (6 dígitos)')" />
            <x-text-input id="code" class="block mt-1 w-full max-w-full text-center tracking-[0.25em] sm:tracking-widest text-base sm:text-lg" type="text" name="code" inputmode="numeric" maxlength="6" pattern="[0-9]{6}" required autofocus />
            <x-input-error :messages="$errors->get('code')" class="mt-2" />
        </div>

        <div class="mt-4">
            <x-input-label for="password" :value="__('Nueva contraseña')" />
            <x-text-input id="password" class="block mt-1 w-full" type="password" name="password" required autocomplete="new-password" />
            <x-input-error :messages="$errors->get('password')" class="mt-2" />
        </div>

        <div class="mt-4">
            <x-input-label for="password_confirmation" :value="__('Confirmar nueva contraseña')" />
            <x-text-input id="password_confirmation" class="block mt-1 w-full" type="password" name="password_confirmation" required autocomplete="new-password" />
            <x-input-error :messages="$errors->get('password_confirmation')" class="mt-2" />
        </div>

        <div class="flex flex-col-reverse sm:flex-row sm:items-center sm:justify-between gap-3 mt-6">
            <a href="{{ route('password.request') }}" class="underline text-sm text-center sm:text-left text-gray-600 hover:text-gray-900">
                Solicitar otro código
            </a>
            <x-primary-button class="w-full sm:w-auto justify-center">
                Actualizar contraseña
            </x-primary-button>
        </div>
    </form>
</x-guest-layout>
