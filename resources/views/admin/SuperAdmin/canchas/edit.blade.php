@extends('admin.layouts.app')

@section('content')
    <div class="container py-4">
        @component('components.card-form', [
            'titulo' => 'Editar Cancha',
            'show' => false,
        ])
            <form action="{{ route('canchas.update', $cancha->id) }}" method="post" enctype="multipart/form-data">
                @csrf
                @method('PUT')

                <div class="mb-3">
                    <label for="centro_deportivo_id" class="form-label">Centro Deportivo (Sede)</label>
                    <select class="form-control" id="centro_deportivo_id" name="centro_deportivo_id" required>
                        <option value="">Seleccione un centro deportivo</option>
                        @foreach ($centrosDeportivos as $centro)
                            <option value="{{ $centro->id }}" {{ old('centro_deportivo_id', $cancha->centro_deportivo_id) == $centro->id ? 'selected' : '' }}>
                                {{ $centro->nombre }} — {{ $centro->municipio?->nombre ?? 'Sin ciudad' }}
                            </option>
                        @endforeach
                    </select>
                </div>

                <div class="mb-3">
                    <label for="nombre" class="form-label">Nombre de la cancha</label>
                    <input type="text" id="nombre" name="nombre" class="form-control" value="{{ old('nombre', $cancha->nombre) }}" required>
                </div>

                <div class="mb-3">
                    <label for="precio" class="form-label">Precio por hora ($ COP)</label>
                    <input type="number" id="precio" name="precio" class="form-control" value="{{ old('precio', $cancha->precio) }}" min="1000" required>
                </div>

                <div class="mb-3">
                    <label for="imagen" class="form-label">Imagen</label>
                    <input type="file" name="imagen" accept="image/*" id="imagen" class="form-control">
                    @if ($cancha->imagen)
                        <p class="mt-2">
                            Imagen actual:
                            <img src="{{ asset('img/' . $cancha->imagen) }}" width="120" alt="{{ $cancha->nombre }}" class="rounded border">
                        </p>
                    @endif
                </div>

                <div class="mb-3">
                    <label for="descripcion" class="form-label">Descripción</label>
                    <textarea id="descripcion" name="descripcion" class="form-control">{{ old('descripcion', $cancha->descripcion) }}</textarea>
                </div>

                <div class="mb-3 form-check">
                    <input type="hidden" name="activo" value="0">
                    <input type="checkbox" class="form-check-input" id="activo" name="activo" value="1" {{ old('activo', $cancha->activo) ? 'checked' : '' }}>
                    <label class="form-check-label" for="activo">Cancha activa</label>
                </div>

                <button type="submit" class="btn btn-primary">Actualizar datos</button>
                <a href="{{ route('canchas.listar') }}" class="btn btn-secondary">Volver a Canchas</a>
            </form>
        @endcomponent
    </div>
@endsection
