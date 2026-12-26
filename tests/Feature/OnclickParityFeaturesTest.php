<?php

namespace Tests\Feature;

use App\Models\Cancha;
use App\Models\CentroDeportivo;
use App\Models\Departamento;
use App\Models\Municipio;
use App\Models\Pago;
use App\Models\Reserva;
use App\Models\TipoPersona;
use App\Models\User;
use App\Models\VerificationCode;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Mail;
use Laravel\Sanctum\Sanctum;
use Tests\TestCase;

class OnclickParityFeaturesTest extends TestCase
{
    use RefreshDatabase;

    private Municipio $municipio;
    private int $userRoleId;
    private int $adminRoleId;

    protected function setUp(): void
    {
        parent::setUp();

        $dep = Departamento::create(['codigo' => '11', 'nombre' => 'Bogotá D.C.']);
        $this->municipio = Municipio::create([
            'codigo' => '11001',
            'nombre' => 'Bogotá',
            'departamento_id' => $dep->id,
        ]);

        $this->userRoleId = TipoPersona::firstOrCreate(['tipo_persona' => User::ROLE_USUARIO])->id;
        $this->adminRoleId = TipoPersona::firstOrCreate(['tipo_persona' => User::ROLE_ADMINISTRADOR])->id;
    }

    private function makeAdmin(): User
    {
        return User::factory()->create([
            'name' => 'Admin',
            'apellido' => 'Onclick',
            'telefono' => '3001112233',
            'direccion' => 'Calle 1 # 2-3',
            'municipio_id' => $this->municipio->id,
            'tipo_persona_id' => $this->adminRoleId,
            'activo' => true,
        ]);
    }

    private function makeRegularUser(): User
    {
        return User::factory()->create([
            'name' => 'Cliente',
            'apellido' => 'Prueba',
            'telefono' => '3009998877',
            'direccion' => 'Carrera 5 # 10-20',
            'municipio_id' => $this->municipio->id,
            'tipo_persona_id' => $this->userRoleId,
            'activo' => true,
        ]);
    }

    public function test_web_and_api_register_allow_optional_second_name_and_lastname(): void
    {
        $webResp = $this->post('/register', [
            'name' => 'Laura',
            'senombre' => '',
            'apellido' => 'Gómez',
            'seapellido' => '',
            'telefono' => '3101234567',
            'direccion' => 'Calle 10 # 20-30',
            'departamento_id' => $this->municipio->departamento_id,
            'municipio_id' => $this->municipio->id,
            'email' => 'laura.web@onclick.test',
            'password' => 'Clave1234',
            'password_confirmation' => 'Clave1234',
        ]);
        $webResp->assertRedirect(route('login'));

        $laura = User::where('email', 'laura.web@onclick.test')->firstOrFail();
        $this->assertNull($laura->senombre);
        $this->assertNull($laura->seapellido);

        $apiResp = $this->postJson('/api/register', [
            'name' => 'Carlos',
            'apellido' => 'Pérez',
            'telefono' => '3112223344',
            'direccion' => 'Carrera 9 # 8-7',
            'municipio_id' => $this->municipio->id,
            'email' => 'carlos.api@onclick.test',
            'password' => 'Clave1234',
            'password_confirmation' => 'Clave1234',
        ]);
        $apiResp->assertCreated();

        $carlos = User::where('email', 'carlos.api@onclick.test')->firstOrFail();
        $this->assertNull($carlos->senombre);
        $this->assertNull($carlos->seapellido);
    }

    public function test_failed_otp_resend_does_not_invalidate_previous_valid_code_and_reports_honestly(): void
    {
        $gasUrl = 'https://script.google.com/macros/s/fake-test/exec';
        config([
            'mail.default' => 'gas',
            'mail.from.address' => 'no-reply@onclick.test',
            'mail.from.name' => 'Onclick',
            'mail.mailers.gas.endpoint' => $gasUrl,
            'mail.mailers.gas.secret' => 'test-secret-xyz',
        ]);
        Mail::purge('gas');

        $user = $this->makeRegularUser();
        $first = VerificationCode::create([
            'user_id' => $user->id,
            'code' => '123456',
            'type' => VerificationCode::TYPE_LOGIN_2FA,
            'expires_at' => now()->addMinutes(10),
            'used' => false,
        ]);
        // Simula que ya pasó el cooldown de 60 segundos
        $first->forceFill(['created_at' => now()->subSeconds(90)])->save();

        Http::fake([
            $gasUrl => Http::response('<html>Login required</html>', 200, ['Content-Type' => 'text/html']),
        ]);

        $resp = $this->postJson('/api/verify-2fa/resend', ['email' => $user->email]);
        $resp->assertOk()->assertJson(['mail_sent' => false]);

        $this->assertFalse($first->fresh()->used);

        // Además valida que forgot-password no finja éxito cuando GAS falla
        $forgotResp = $this->postJson('/api/forgot-password', ['email' => $user->email]);
        $forgotResp->assertOk()->assertJson(['mail_sent' => false]);
        $this->assertStringNotContainsString(
            'Código de recuperación enviado',
            (string) $forgotResp->json('message')
        );
    }

    public function test_otp_resend_respects_cooldown_on_api(): void
    {
        $user = $this->makeRegularUser();
        VerificationCode::create([
            'user_id' => $user->id,
            'code' => '654321',
            'type' => VerificationCode::TYPE_LOGIN_2FA,
            'expires_at' => now()->addMinutes(10),
            'used' => false,
        ]);

        $resp = $this->postJson('/api/verify-2fa/resend', ['email' => $user->email]);
        $resp->assertStatus(429)->assertJson(['mail_sent' => false]);
    }

    public function test_admin_crud_and_safe_deletion_for_sedes_and_canchas(): void
    {
        $regular = $this->makeRegularUser();
        Sanctum::actingAs($regular);

        $this->postJson('/api/admin/centros-deportivos', [])->assertForbidden();
        $this->getJson('/api/admin/dashboard/stats')->assertForbidden();

        $admin = $this->makeAdmin();
        Sanctum::actingAs($admin);

        $createCentro = $this->postJson('/api/admin/centros-deportivos', [
            'nombre' => 'Sede Norte',
            'direccion' => 'Av 19 # 120-10',
            'telefono' => '3001231231',
            'numero_canchas' => 2,
            'municipio_id' => $this->municipio->id,
            'descripcion' => 'Excelente sede',
            'parqueadero' => 'si',
        ])->assertCreated();
        $centroId = $createCentro->json('data.id');

        $createCancha = $this->postJson('/api/admin/canchas', [
            'centro_deportivo_id' => $centroId,
            'nombre' => 'Cancha Sintética 1',
            'precio' => 80000,
            'descripcion' => 'Fútbol 5',
        ])->assertCreated();
        $canchaId = $createCancha->json('data.id');

        // Sede con cancha asociada -> desactiva en lugar de borrar
        $this->deleteJson("/api/admin/centros-deportivos/{$centroId}")
            ->assertOk()
            ->assertJson(['action' => 'deactivated']);
        $this->assertFalse(CentroDeportivo::findOrFail($centroId)->activo);

        // Reactivar
        $this->patchJson("/api/admin/centros-deportivos/{$centroId}/estado")
            ->assertOk();
        $this->assertTrue(CentroDeportivo::findOrFail($centroId)->activo);

        // Cancha con reserva + pago -> desactiva y conserva historial
        $reserva = Reserva::create([
            'cancha_id' => $canchaId,
            'user_id' => $regular->id,
            'nombre_cliente' => 'Cliente Prueba',
            'telefono_cliente' => '3009998877',
            'email_cliente' => $regular->email,
            'fecha_reserva' => now()->addDay()->setTime(18, 0),
            'duracion' => 1,
            'total_precio' => 80000,
            'estado' => Reserva::ESTADO_CONFIRMADA,
        ]);
        Pago::create([
            'reserva_id' => $reserva->id,
            'user_id' => $regular->id,
            'monto' => 80000,
            'metodo_pago' => 'nequi',
            'estado' => Pago::ESTADO_PAGADO,
            'fecha_pago' => now(),
        ]);

        $this->deleteJson("/api/admin/canchas/{$canchaId}")
            ->assertOk()
            ->assertJson(['action' => 'deactivated']);
        $this->assertFalse(Cancha::findOrFail($canchaId)->activo);
        $this->assertDatabaseHas('pagos', ['reserva_id' => $reserva->id, 'estado' => Pago::ESTADO_PAGADO]);

        // Cancha sin reservas -> elimina definitivamente
        $emptyCancha = Cancha::create([
            'centro_deportivo_id' => $centroId,
            'nombre' => 'Cancha Temporal',
            'precio' => 50000,
            'activo' => true,
        ]);
        $this->deleteJson("/api/admin/canchas/{$emptyCancha->id}")
            ->assertOk()
            ->assertJson(['action' => 'deleted']);
        $this->assertDatabaseMissing('canchas', ['id' => $emptyCancha->id]);

        // Sede sin canchas -> elimina definitivamente
        $emptyCentro = CentroDeportivo::create([
            'nombre' => 'Sede Temporal',
            'direccion' => 'Calle 99 # 99-99',
            'telefono' => '3000000000',
            'numero_canchas' => 1,
            'municipio_id' => $this->municipio->id,
            'parqueadero' => 'no',
            'activo' => true,
        ]);
        $this->deleteJson("/api/admin/centros-deportivos/{$emptyCentro->id}")
            ->assertOk()
            ->assertJson(['action' => 'deleted']);
        $this->assertDatabaseMissing('centro_deportivos', ['id' => $emptyCentro->id]);
    }

    public function test_dashboard_stats_api_and_web_share_same_real_metrics(): void
    {
        $admin = $this->makeAdmin();
        $centro = CentroDeportivo::create([
            'nombre' => 'Sede Central',
            'direccion' => 'Calle 50 # 20-10',
            'telefono' => '3005551234',
            'numero_canchas' => 2,
            'municipio_id' => $this->municipio->id,
            'parqueadero' => 'si',
            'activo' => true,
        ]);
        $cancha = Cancha::create([
            'centro_deportivo_id' => $centro->id,
            'nombre' => 'Cancha Estelar',
            'precio' => 100000,
            'activo' => true,
        ]);
        $reserva = Reserva::create([
            'cancha_id' => $cancha->id,
            'user_id' => $admin->id,
            'nombre_cliente' => 'Admin Onclick',
            'telefono_cliente' => '3001112233',
            'email_cliente' => $admin->email,
            'fecha_reserva' => now()->setTime(19, 0),
            'duracion' => 1,
            'total_precio' => 100000,
            'estado' => Reserva::ESTADO_CONFIRMADA,
        ]);
        Pago::create([
            'reserva_id' => $reserva->id,
            'user_id' => $admin->id,
            'monto' => 100000,
            'metodo_pago' => 'pse',
            'estado' => Pago::ESTADO_PAGADO,
            'fecha_pago' => now(),
        ]);
        // Pago pendiente NO debe sumarse a ingresos confirmados
        Pago::create([
            'reserva_id' => $reserva->id,
            'user_id' => $admin->id,
            'monto' => 50000,
            'metodo_pago' => 'efectivo',
            'estado' => Pago::ESTADO_PENDIENTE,
        ]);

        Sanctum::actingAs($admin);
        $apiStats = $this->getJson('/api/admin/dashboard/stats')->assertOk();
        $this->assertEquals(100000, $apiStats->json('data.kpis.ingresos_mes_actual'));
        $this->assertEquals(100000, $apiStats->json('data.kpis.ingresos_total_acumulado'));
        $this->assertEquals(1, $apiStats->json('data.kpis.pagos_pendientes'));
        $this->assertCount(6, $apiStats->json('data.ingresos_por_mes'));
        $this->assertCount(7, $apiStats->json('data.demanda_por_dia'));
        $this->assertSame('Cancha Estelar', $apiStats->json('data.canchas_mas_solicitadas.0.nombre'));

        // Vista Web del dashboard también carga sin errores
        $this->actingAs($admin)
            ->get('/admin/dashboard')
            ->assertOk()
            ->assertSee('Pagos Confirmados (Últimos 6 Meses)')
            ->assertSee('Canchas Más Solicitadas (Top 8)')
            ->assertSee('Demanda por Día de la Semana');
    }
}
