@php
    $teamMembers = [
        [
            'id' => 'jorge',
            'nombre' => 'Jorge Luis Barón Moreno',
            'rol' => 'Desarrollador Frontend y Diseño UI/UX',
            'descripcion' => 'Jorge desarrolla las interfaces de usuario y garantiza una experiencia visual moderna, accesible y 100% responsive en computador y celular.',
            'imagen' => 'img/avatar-jorge.jpg',
        ],
        [
            'id' => 'kevin',
            'nombre' => 'Kevin Albeiro Díaz Altamar',
            'rol' => 'Analista Funcional y Documentador Técnico',
            'descripcion' => 'Kevin lidera el levantamiento de requerimientos, el modelado del sistema y la elaboración de la documentación técnica y manuales de usuario de Onclick.',
            'imagen' => 'img/avatar-kevin.jpg',
        ],
        [
            'id' => 'yesid',
            'nombre' => 'Yesid Arroyo Sanchez',
            'rol' => 'Líder Técnico y Desarrollador Backend',
            'descripcion' => 'Yesid diseña la arquitectura del servidor, gestiona la base de datos y desarrolla la lógica de negocio, seguridad e integración de reservas y pagos.',
            'imagen' => 'img/avatar-yesid.jpg',
        ],
    ];
@endphp

<div class="untree_co-section">
    <div class="container">
        <div class="row mb-5">
            <div class="col-lg-6 mx-auto text-center">
                <h2 class="section-title">Nuestro equipo de desarrollo</h2>
            </div>
        </div>

        <div class="row justify-content-center g-4">
            @foreach ($teamMembers as $member)
                <div class="col-12 col-sm-6 col-lg-4 mb-4 text-center">
                    <div class="card h-100 w-100 border-0 shadow-sm overflow-hidden">
                        <div class="d-flex justify-content-center align-items-center pt-4 pb-2" style="background-color: #eff2f1;">
                            <img
                                src="{{ asset($member['imagen']) }}"
                                alt="Avatar de {{ $member['nombre'] }} - {{ $member['rol'] }}"
                                class="rounded-circle shadow-sm"
                                style="width: 180px; height: 180px; object-fit: cover; border: 4px solid #3b5d50;"
                            >
                        </div>
                        <div class="card-body d-flex flex-column text-center">
                            <h3 class="h5 fw-bold mb-1">{{ $member['nombre'] }}</h3>
                            <span class="d-block text-success fw-semibold small mb-3">{{ $member['rol'] }}</span>
                            <p class="small text-muted flex-grow-1 mb-3">{{ $member['descripcion'] }}</p>
                            <button
                                type="button"
                                class="btn btn-primary btn-sm mt-auto"
                                data-bs-toggle="modal"
                                data-bs-target="#teamModal-{{ $member['id'] }}"
                            >
                                Ver más
                            </button>
                        </div>
                    </div>
                </div>
            @endforeach
        </div>

        @foreach ($teamMembers as $member)
            <div class="modal fade" id="teamModal-{{ $member['id'] }}" tabindex="-1" aria-labelledby="teamModalLabel-{{ $member['id'] }}" aria-hidden="true">
                <div class="modal-dialog modal-dialog-centered modal-dialog-scrollable">
                    <div class="modal-content">
                        <div class="modal-header text-white" style="background-color: #3b5d50;">
                            <h3 class="modal-title h5 mb-0" id="teamModalLabel-{{ $member['id'] }}">{{ $member['nombre'] }}</h3>
                            <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Cerrar"></button>
                        </div>
                        <div class="modal-body text-center">
                            <img
                                src="{{ asset($member['imagen']) }}"
                                alt="Avatar de {{ $member['nombre'] }} - {{ $member['rol'] }}"
                                class="rounded-circle shadow-sm mb-3"
                                style="width: 180px; height: 180px; object-fit: cover; border: 4px solid #3b5d50;"
                            >
                            <p class="fw-semibold text-success mb-2">{{ $member['rol'] }}</p>
                            <p class="text-muted mb-0">{{ $member['descripcion'] }}</p>
                        </div>
                        <div class="modal-footer">
                            <button type="button" class="btn btn-outline-secondary btn-sm" data-bs-dismiss="modal">Cerrar</button>
                        </div>
                    </div>
                </div>
            </div>
        @endforeach
    </div>
</div>
