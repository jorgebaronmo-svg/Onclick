<?php

namespace App\Services;

use App\Models\Cancha;
use App\Models\CentroDeportivo;

class CatalogManagementService
{
    /**
     * Elimina una sede si no tiene canchas ni referencias dependientes.
     * Si tiene dependencias, la desactiva (activo = false) para no perder historial.
     *
     * @return array{action: string, message: string, dependencies_count: int, centro: ?CentroDeportivo}
     */
    public function removeCentro(CentroDeportivo $centro): array
    {
        $canchasCount = $centro->canchas()->count();
        $horarioRefsCount = CentroDeportivo::where('horario_id', $centro->id)
            ->where('id', '!=', $centro->id)
            ->count();

        if ($canchasCount > 0 || $horarioRefsCount > 0) {
            $centro->forceFill(['activo' => false])->save();

            return [
                'action' => 'deactivated',
                'message' => $canchasCount > 0
                    ? "No se eliminó definitivamente la sede '{$centro->nombre}' porque tiene {$canchasCount} cancha(s) asociada(s). Fue desactivada para conservar el historial de reservas y pagos."
                    : "No se eliminó definitivamente la sede '{$centro->nombre}' porque tiene {$horarioRefsCount} sede(s) referenciando su horario. Fue desactivada para conservar la integridad de los datos.",
                'dependencies_count' => $canchasCount + $horarioRefsCount,
                'centro' => $centro->fresh('municipio.departamento'),
            ];
        }

        $nombre = $centro->nombre;
        $centro->delete();

        return [
            'action' => 'deleted',
            'message' => "Sede '{$nombre}' eliminada definitivamente.",
            'dependencies_count' => 0,
            'centro' => null,
        ];
    }

    /**
     * Elimina una cancha si no tiene reservas asociadas.
     * Si tiene reservas (activas o históricas), la desactiva para evitar el borrado en cascada
     * de reservas y pagos (FK reservas.cancha_id -> ON DELETE CASCADE y pagos.reserva_id -> ON DELETE CASCADE).
     *
     * @return array{action: string, message: string, dependencies_count: int, cancha: ?Cancha}
     */
    public function removeCancha(Cancha $cancha): array
    {
        $reservasCount = $cancha->reservas()->count();

        if ($reservasCount > 0) {
            $cancha->forceFill(['activo' => false])->save();

            return [
                'action' => 'deactivated',
                'message' => "No se eliminó definitivamente la cancha '{$cancha->nombre}' porque tiene {$reservasCount} reserva(s) asociada(s). Fue desactivada para conservar el historial de reservas y pagos.",
                'dependencies_count' => $reservasCount,
                'cancha' => $cancha->fresh('centroDeportivo.municipio'),
            ];
        }

        $nombre = $cancha->nombre;
        $cancha->delete();

        return [
            'action' => 'deleted',
            'message' => "Cancha '{$nombre}' eliminada definitivamente.",
            'dependencies_count' => 0,
            'cancha' => null,
        ];
    }
}
