@php
    $teamMembers = [
        [
            'id' => 'jorge',
            'nombre' => 'Jorge Luis Barón Moreno',
            'rol' => 'Desarrollador Frontend y Diseño UI/UX',
            'descripcion' => 'Jorge desarrolla las interfaces de usuario y garantiza una experiencia visual moderna, accesible y 100% responsive en computador y celular.',
            'imagen' => 'img/yo.jpg',
        ],
        [
            'id' => 'kevin',
            'nombre' => 'Kevin Albeiro Díaz Altamar',
            'rol' => 'Analista Funcional y Documentador Técnico',
            'descripcion' => 'Kevin lidera el levantamiento de requerimientos, el modelado del sistema y la elaboración de la documentación técnica y manuales de usuario de Onclick.',
            'imagen' => 'images/heider.webp',
        ],
        [
            'id' => 'yesid',
            'nombre' => 'Yesid Arroyo Sanchez',
            'rol' => 'Líder Técnico y Desarrollador Backend',
            'descripcion' => 'Yesid diseña la arquitectura del servidor, gestiona la base de datos y desarrolla la lógica de negocio, seguridad e integración de reservas y pagos.',
            'imagen' => 'images/yesid.jpg',
        ],
        [
            'id' => 'andres',
            'nombre' => 'Andrés Felipe Quevedo Castañeda',
            'rol' => 'Aseguramiento de Calidad (QA) y Tester',
            'descripcion' => 'Andrés diseña y ejecuta pruebas funcionales, de usabilidad y rendimiento para detectar errores y validar que cada módulo funcione sin fallos.',
            'imagen' => 'images/person_2.jpg',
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
                <div class="col-12 col-sm-6 col-lg-3 mb-4 text-center">
                    <div class="card h-100 w-100 border-0 shadow-sm">
                        <img
                            src="{{ asset($member['imagen']) }}"
                            alt="{{ $member['nombre'] }} - {{ $member['rol'] }}"
                            class="card-img-top img-fluid"
                            style="height: 240px; object-fit: cover;"
                        >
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
                                alt="{{ $member['nombre'] }} - {{ $member['rol'] }}"
                                class="img-fluid rounded mb-3"
                                style="max-height: 240px; object-fit: cover;"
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
