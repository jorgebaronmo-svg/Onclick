<x-guest-layout>
    <form method="POST" action="{{ route('register') }}">
        @csrf

        <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <!-- Primer nombre -->
            <div>
                <x-input-label for="name" :value="__('Primer nombre')" />
                <x-text-input id="name" class="block mt-1 w-full" type="text" name="name" :value="old('name')" required
                    autofocus autocomplete="given-name" />
                <x-input-error :messages="$errors->get('name')" class="mt-2" />
            </div>
            <!-- Segundo nombre (opcional) -->
            <div>
                <x-input-label for="senombre" :value="__('Segundo nombre (opcional)')" />
                <x-text-input id="senombre" class="block mt-1 w-full" type="text" name="senombre" :value="old('senombre')"
                    autocomplete="additional-name" />
                <x-input-error :messages="$errors->get('senombre')" class="mt-2" />
            </div>
            <!-- Primer apellido -->
            <div>
                <x-input-label for="apellido" :value="__('Primer apellido')" />
                <x-text-input id="apellido" class="block mt-1 w-full" type="text" name="apellido" :value="old('apellido')"
                    required autocomplete="family-name" />
                <x-input-error :messages="$errors->get('apellido')" class="mt-2" />
            </div>
            <!-- Segundo apellido (opcional) -->
            <div>
                <x-input-label for="seapellido" :value="__('Segundo apellido (opcional)')" />
                <x-text-input id="seapellido" class="block mt-1 w-full" type="text" name="seapellido" :value="old('seapellido')"
                    autocomplete="off" />
                <x-input-error :messages="$errors->get('seapellido')" class="mt-2" />
            </div>
        </div>
        <!-- Teléfono -->
        <div class="mt-4">
            <x-input-label for="telefono" :value="__('Teléfono')" />
            <x-text-input id="telefono" class="block mt-1 w-full" type="text" name="telefono" :value="old('telefono')"
                required autocomplete="tel" />
            <x-input-error :messages="$errors->get('telefono')" class="mt-2" />
        </div>
        <!-- Dirección -->
        <div class="mt-4">
            <x-input-label for="direccion" :value="__('Dirección')" />
            <x-text-input id="direccion" class="block mt-1 w-full" type="text" name="direccion" :value="old('direccion')"
                required autocomplete="street-address" />
            <x-input-error :messages="$errors->get('direccion')" class="mt-2" />
        </div>
        <!-- departamento -->
        <div class="mt-4">
            <x-input-label for="departamento_id" :value="__('Departamento')" />
            <select
                id="departamento_id"
                name="departamento_id"
                class="border-gray-300 dark:border-gray-700 dark:bg-gray-900 dark:text-gray-300 focus:border-[#3b5d50] dark:focus:border-[#3b5d50] focus:ring-[#3b5d50] dark:focus:ring-[#3b5d50] rounded-md shadow-sm block mt-1 w-full"
                required
            >
                <option value="">Selecciona un departamento</option>
                @foreach ($departamentos as $departamento)
                    <option value="{{ $departamento->id }}" {{ old('departamento_id') == $departamento->id ? 'selected' : '' }}>
                        {{ $departamento->nombre }}
                    </option>
                @endforeach
            </select>
            <x-input-error :messages="$errors->get('departamento_id')" class="mt-2" />
        </div>

        <!-- municipios -->
        <div class="mt-4">
            <x-input-label for="municipio_id" :value="__('Municipio')" />
            <select
                id="municipio_id"
                name="municipio_id"
                class="border-gray-300 dark:border-gray-700 dark:bg-gray-900 dark:text-gray-300 focus:border-[#3b5d50] dark:focus:border-[#3b5d50] focus:ring-[#3b5d50] dark:focus:ring-[#3b5d50] rounded-md shadow-sm block mt-1 w-full"
                required
                disabled
            >
                <option value="">Primero selecciona un departamento</option>
            </select>
            <x-input-error :messages="$errors->get('municipio_id')" class="mt-2" />
        </div>
        <!-- Correo electrónico -->
        <div class="mt-4">
            <x-input-label for="email" :value="__('Correo electrónico')" />
            <x-text-input id="email" class="block mt-1 w-full" type="email" name="email" :value="old('email')"
                required autocomplete="username" />
            <x-input-error :messages="$errors->get('email')" class="mt-2" />
        </div>

        <!-- Contraseña -->
        <div class="mt-4">
            <x-input-label for="password" :value="__('Contraseña')" />

            <x-text-input id="password" class="block mt-1 w-full" type="password" name="password" required
                autocomplete="new-password" />

            <x-input-error :messages="$errors->get('password')" class="mt-2" />
        </div>

        <!-- Confirmar contraseña -->
        <div class="mt-4">
            <x-input-label for="password_confirmation" :value="__('Confirmar contraseña')" />

            <x-text-input id="password_confirmation" class="block mt-1 w-full" type="password"
                name="password_confirmation" required autocomplete="new-password" />

            <x-input-error :messages="$errors->get('password_confirmation')" class="mt-2" />
        </div>

        <div class="flex flex-col-reverse sm:flex-row sm:items-center sm:justify-end gap-3 mt-6">
            <a class="underline text-sm text-center sm:text-left text-gray-600 dark:text-gray-400 hover:text-gray-900 dark:hover:text-gray-100 rounded-md focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-indigo-500 dark:focus:ring-offset-gray-800"
                href="{{ route('login') }}">
                {{ __('¿Ya tienes una cuenta?') }}
            </a>

            <x-primary-button class="w-full sm:w-auto sm:ms-4 justify-center">
                {{ __('Registrarse') }}
            </x-primary-button>
        </div>
    </form>

    <script>
        document.addEventListener('DOMContentLoaded', function () {
            const municipiosPorDepartamento = @json($municipiosPorDepartamento);
            const departamentoSelect = document.getElementById('departamento_id');
            const municipioSelect = document.getElementById('municipio_id');
            const oldMunicipioId = @json(old('municipio_id'));

            function renderMunicipios(departamentoId, selectedMunicipioId = '') {
                const municipios = municipiosPorDepartamento[departamentoId] || [];
                const placeholder = document.createElement('option');
                placeholder.value = '';
                placeholder.textContent = municipios.length
                    ? 'Selecciona un municipio'
                    : 'Primero selecciona un departamento';

                const options = [placeholder];
                municipios.forEach(function (municipio) {
                    const option = document.createElement('option');
                    option.value = String(municipio.id);
                    option.textContent = municipio.nombre;
                    if (String(selectedMunicipioId) === String(municipio.id)) {
                        option.selected = true;
                    }
                    options.push(option);
                });

                municipioSelect.replaceChildren(...options);
                municipioSelect.disabled = municipios.length === 0;
            }

            departamentoSelect.addEventListener('change', function () {
                renderMunicipios(departamentoSelect.value);
            });

            if (departamentoSelect.value) {
                renderMunicipios(departamentoSelect.value, oldMunicipioId || '');
            }
        });
    </script>
</x-guest-layout>
