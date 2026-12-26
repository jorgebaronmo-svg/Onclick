@extends('admin.layouts.app')

@section('content')
    <div class="container py-4">
        @component('components.card-form', [
            'titulo' => 'Gestión de Canchas',
            'show' => false,
        ])
            <form method="GET" action="{{ route('canchas.listar') }}" class="row mb-4 align-items-end">
                <div class="col-md-6">
                    <label for="centro_deportivo_id" class="form-label">Filtrar por sede</label>
                    <select name="centro_deportivo_id" id="centro_deportivo_id" class="form-control">
                        <option value="">Todas las sedes</option>
                        @foreach ($centrosDeportivos as $centro)
                            <option value="{{ $centro->id }}" {{ request('centro_deportivo_id') == $centro->id ? 'selected' : '' }}>
                                {{ $centro->nombre }} — {{ $centro->municipio?->nombre ?? 'Sin ciudad' }}
                            </option>
                        @endforeach
                    </select>
                </div>
                <div class="col-md-6 mt-2 mt-md-0 d-flex" style="gap: 0.5rem;">
                    <button type="submit" class="btn btn-primary btn-sm">Filtrar</button>
                    <a href="{{ route('canchas.create') }}" class="btn btn-success btn-sm">+ Nueva Cancha</a>
                </div>
            </form>

            <div class="row">
                @forelse ($canchas as $cancha)
                    <div class="col-12 col-md-6 col-lg-4 mb-4">
                        <div class="card h-100">
                            <img src="{{ asset('img/' . ($cancha->imagen ?: 'can1.jpg')) }}" class="card-img-top" alt="{{ $cancha->nombre }}" style="height: 220px; object-fit: cover;">
                            <div class="card-body">
                                <div class="d-flex justify-content-between align-items-start mb-2">
                                    <h5 class="card-title mb-0">{{ $cancha->nombre }}</h5>
                                    <span class="badge badge-{{ $cancha->activo ? 'success' : 'warning' }}">
                                        {{ $cancha->activo ? 'Activa' : 'Mantenimiento' }}
                                    </span>
                                </div>
                                <p class="card-text small">
                                    <strong>Sede:</strong> {{ $cancha->centroDeportivo?->nombre ?? 'Sin sede' }}<br>
                                    <strong>Ciudad:</strong> {{ $cancha->centroDeportivo?->municipio?->nombre ?? '-' }}<br>
                                    <strong>Precio/hora:</strong> $ {{ number_format((float) $cancha->precio, 0, ',', '.') }}<br>
                                    <strong>Descripción:</strong> {{ $cancha->descripcion }}
                                </p>
                            </div>
                            <div class="card-footer d-flex justify-content-between flex-wrap" style="gap: 0.4rem;">
                                <a href="{{ route('canchas.edit', $cancha->id) }}" class="btn btn-warning btn-sm">Editar</a>

                                <form action="{{ route('admin.canchas.toggle', $cancha->id) }}" method="POST">
                                    @csrf
                                    @method('PATCH')
                                    <button type="submit" class="btn btn-sm btn-{{ $cancha->activo ? 'secondary' : 'success' }}">
                                        {{ $cancha->activo ? 'Mantenimiento' : 'Activar' }}
                                    </button>
                                </form>

                                <form action="{{ route('canchas.destroy', $cancha->id) }}" method="POST" onsubmit="return confirm('¿Seguro que deseas eliminar la cancha {{ addslashes($cancha->nombre) }}? Si tiene reservas asociadas se desactivará para conservar el historial y los pagos.');">
                                    @csrf
                                    @method('DELETE')
                                    <button type="submit" class="btn btn-danger btn-sm">Eliminar</button>
                                </form>
                            </div>
                        </div>
                    </div>
                @empty
                    <div class="col-12">
                        <p class="text-muted">No hay canchas registradas.</p>
                    </div>
                @endforelse
            </div>
        @endcomponent
    </div>
@endsection
