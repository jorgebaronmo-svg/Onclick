@extends('admin.layouts.app')

@section('content')
    <div class="container py-4">
        @component('components.card-form', [
            'titulo' => 'Lista de Centros Deportivos (Sedes)',
            'show' => false,
        ])
            <div class="mb-3">
                <a href="{{ route('centroDeportivo.create') }}" class="btn btn-success btn-sm">
                    + Nuevo Centro Deportivo
                </a>
            </div>
            <div class="row">
                @forelse ($centrosDeportivos as $centroDeportivo)
                    <div class="col-12 col-md-6 col-lg-4 mb-4">
                        <div class="card h-100">
                            <img src="{{ asset('img/' . ($centroDeportivo->imagen ?: 'estadio1.webp')) }}" class="card-img-top" alt="{{ $centroDeportivo->nombre }}" style="height: 220px; object-fit: cover;">
                            <div class="card-body">
                                <div class="d-flex justify-content-between align-items-start mb-2">
                                    <a href="{{ route('canchas.listar', ['centro_deportivo_id' => $centroDeportivo->id]) }}" class="h5 text-decoration-none text-success mb-0">
                                        {{ $centroDeportivo->nombre }}
                                    </a>
                                    <span class="badge badge-{{ $centroDeportivo->activo ? 'success' : 'secondary' }}">
                                        {{ $centroDeportivo->activo ? 'Activa' : 'Desactivada' }}
                                    </span>
                                </div>
                                <p class="card-text small">
                                    <strong>Ciudad:</strong> {{ $centroDeportivo->municipio?->nombre ?? 'Sin ubicación' }} ({{ $centroDeportivo->municipio?->departamento?->nombre ?? '-' }})<br>
                                    <strong>Dirección:</strong> {{ $centroDeportivo->direccion }}<br>
                                    <strong>Teléfono:</strong> {{ $centroDeportivo->telefono }}<br>
                                    <strong>Número de Canchas:</strong> {{ $centroDeportivo->numero_canchas }}<br>
                                    <strong>Parqueadero:</strong> {{ ucfirst($centroDeportivo->parqueadero ?? 'no') }}<br>
                                    <strong>Descripción:</strong> {{ $centroDeportivo->descripcion }}
                                </p>
                            </div>
                            <div class="card-footer d-flex justify-content-between flex-wrap" style="gap: 0.4rem;">
                                <a href="{{ route('centroDeportivo.edit', $centroDeportivo->id) }}" class="btn btn-primary btn-sm">
                                    Editar
                                </a>

                                <form action="{{ route('admin.centros.toggle', $centroDeportivo->id) }}" method="POST">
                                    @csrf
                                    @method('PATCH')
                                    <button type="submit" class="btn btn-sm btn-{{ $centroDeportivo->activo ? 'warning' : 'success' }}">
                                        {{ $centroDeportivo->activo ? 'Desactivar' : 'Activar' }}
                                    </button>
                                </form>

                                <form action="{{ route('centroDeportivo.destroy', $centroDeportivo->id) }}" method="POST" onsubmit="return confirm('¿Seguro que deseas eliminar la sede {{ addslashes($centroDeportivo->nombre) }}? Si tiene canchas asociadas se desactivará para conservar el historial.');">
                                    @csrf
                                    @method('DELETE')
                                    <button type="submit" class="btn btn-danger btn-sm">Eliminar</button>
                                </form>
                            </div>
                        </div>
                    </div>
                @empty
                    <div class="col-12">
                        <p class="text-muted">No hay centros deportivos registrados.</p>
                    </div>
                @endforelse
            </div>
        @endcomponent
    </div>
@endsection
