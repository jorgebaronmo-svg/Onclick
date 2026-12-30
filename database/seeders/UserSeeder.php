<?php

namespace Database\Seeders;

use App\Models\Municipio;
use App\Models\TipoPersona;
use App\Models\User;
use Illuminate\Database\Seeder;
use Illuminate\Support\Facades\Hash;

class UserSeeder extends Seeder
{
    /**
     * Crea el Administrador inicial con los datos definidos en .env.
     * Si faltan, no crea ninguna cuenta.
     */
    public function run(): void
    {
        $adminRoleId = TipoPersona::firstOrCreate(['tipo_persona' => User::ROLE_ADMINISTRADOR])->id;
        TipoPersona::firstOrCreate(['tipo_persona' => User::ROLE_USUARIO]);

        $email = env('SEED_ADMIN_EMAIL');
        $password = env('SEED_ADMIN_PASSWORD');

        if (blank($email) || blank($password)) {
            $this->command?->warn('Administrador no creado: define SEED_ADMIN_EMAIL y SEED_ADMIN_PASSWORD en .env.');

            return;
        }

        // Si el correo ya existe, no modifica su contraseña ni sus datos.
        User::firstOrCreate(
            ['email' => $email],
            [
                'name' => 'Administrador',
                'apellido' => 'Onclick',
                'telefono' => '3000000000',
                'direccion' => 'Sin especificar',
                'municipio_id' => Municipio::query()->value('id'),
                'tipo_persona_id' => $adminRoleId,
                'activo' => true,
                'password' => Hash::make($password),
            ]
        );
    }
}
