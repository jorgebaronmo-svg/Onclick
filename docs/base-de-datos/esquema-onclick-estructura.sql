-- ============================================================================
-- ONCLICK — Sistema de Reservas de Canchas Sintéticas
-- Esquema DDL (SOLO ESTRUCTURA — Sin datos reales ni credenciales)
-- Motor objetivo: MySQL 8.x (compatible con Aiven MySQL, utf8mb4_unicode_ci)
-- Fuente: database/migrations/ del repositorio jorgebaronmo-svg/Onclick
-- Autores actuales: Jorge Luis Barón Moreno, Yesid Arroyo Sanchez,
--                   Kevin Albeiro Díaz Altamar
-- ============================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 1. Catálogo de roles / tipos de persona
CREATE TABLE `tipo_personas` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `tipo_persona` VARCHAR(255) NULL,
    `created_at` TIMESTAMP NULL DEFAULT NULL,
    `updated_at` TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Catálogo de departamentos (Colombia)
CREATE TABLE `departamentos` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `nombre` VARCHAR(255) NULL,
    `codigo` VARCHAR(255) NULL,
    `created_at` TIMESTAMP NULL DEFAULT NULL,
    `updated_at` TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Catálogo de municipios (Colombia)
CREATE TABLE `municipios` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `codigo` VARCHAR(255) NULL,
    `nombre` VARCHAR(255) NULL,
    `departamento_id` BIGINT UNSIGNED NULL,
    `created_at` TIMESTAMP NULL DEFAULT NULL,
    `updated_at` TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (`id`),
    KEY `municipios_departamento_id_foreign` (`departamento_id`),
    CONSTRAINT `municipios_departamento_id_foreign`
        FOREIGN KEY (`departamento_id`) REFERENCES `departamentos` (`id`)
        ON DELETE SET NULL ON UPDATE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Usuarios (Web + API Sanctum + Android)
CREATE TABLE `users` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(255) NOT NULL,
    `senombre` VARCHAR(255) NULL,
    `apellido` VARCHAR(255) NOT NULL,
    `seapellido` VARCHAR(255) NULL,
    `telefono` VARCHAR(255) NOT NULL,
    `direccion` VARCHAR(255) NOT NULL,
    `email` VARCHAR(255) NOT NULL,
    `email_verified_at` TIMESTAMP NULL DEFAULT NULL,
    `password` VARCHAR(255) NOT NULL,
    `municipio_id` BIGINT UNSIGNED NULL,
    `tipo_persona_id` BIGINT UNSIGNED NULL,
    `activo` TINYINT(1) NOT NULL DEFAULT 1,
    `remember_token` VARCHAR(100) NULL DEFAULT NULL,
    `created_at` TIMESTAMP NULL DEFAULT NULL,
    `updated_at` TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `users_email_unique` (`email`),
    KEY `users_municipio_id_foreign` (`municipio_id`),
    KEY `users_tipo_persona_id_foreign` (`tipo_persona_id`),
    CONSTRAINT `users_municipio_id_foreign`
        FOREIGN KEY (`municipio_id`) REFERENCES `municipios` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `users_tipo_persona_id_foreign`
        FOREIGN KEY (`tipo_persona_id`) REFERENCES `tipo_personas` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Centros deportivos (Sedes)
CREATE TABLE `centro_deportivos` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `nombre` VARCHAR(255) NOT NULL,
    `direccion` VARCHAR(255) NOT NULL,
    `telefono` VARCHAR(255) NULL,
    `numero_canchas` INT NOT NULL,
    `imagen` VARCHAR(255) NULL,
    `descripcion` TEXT NULL,
    `parqueadero` ENUM('si','no') NULL,
    `activo` TINYINT(1) NOT NULL DEFAULT 1,
    `municipio_id` BIGINT UNSIGNED NULL,
    `horario_id` BIGINT UNSIGNED NULL,
    `created_at` TIMESTAMP NULL DEFAULT NULL,
    `updated_at` TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `centro_deportivos_direccion_unique` (`direccion`),
    KEY `centro_deportivos_municipio_id_foreign` (`municipio_id`),
    KEY `centro_deportivos_horario_id_foreign` (`horario_id`),
    CONSTRAINT `centro_deportivos_municipio_id_foreign`
        FOREIGN KEY (`municipio_id`) REFERENCES `municipios` (`id`)
        ON DELETE SET NULL ON UPDATE SET NULL,
    CONSTRAINT `centro_deportivos_horario_id_foreign`
        FOREIGN KEY (`horario_id`) REFERENCES `centro_deportivos` (`id`)
        ON DELETE SET NULL ON UPDATE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Horarios de centros deportivos (tabla heredada)
CREATE TABLE `horario_centro_deportivos` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `horarioapertura` TIME NULL,
    `horariocierre` TIME NULL,
    `created_at` TIMESTAMP NULL DEFAULT NULL,
    `updated_at` TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Canchas
CREATE TABLE `canchas` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `nombre` VARCHAR(255) NOT NULL,
    `precio` INT NOT NULL,
    `imagen` VARCHAR(255) NULL,
    `descripcion` VARCHAR(255) NULL,
    `activo` TINYINT(1) NOT NULL DEFAULT 1,
    `centro_deportivo_id` BIGINT UNSIGNED NULL,
    `created_at` TIMESTAMP NULL DEFAULT NULL,
    `updated_at` TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (`id`),
    KEY `canchas_centro_deportivo_id_foreign` (`centro_deportivo_id`),
    CONSTRAINT `canchas_centro_deportivo_id_foreign`
        FOREIGN KEY (`centro_deportivo_id`) REFERENCES `centro_deportivos` (`id`)
        ON DELETE SET NULL ON UPDATE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Reservas (bloques horarios exactos HH:00)
CREATE TABLE `reservas` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `cancha_id` BIGINT UNSIGNED NOT NULL,
    `user_id` BIGINT UNSIGNED NULL,
    `nombre_cliente` VARCHAR(255) NOT NULL,
    `telefono_cliente` VARCHAR(255) NOT NULL,
    `email_cliente` VARCHAR(255) NOT NULL,
    `fecha_reserva` DATETIME NOT NULL,
    `duracion` INT NOT NULL,
    `total_precio` DECIMAL(8,2) NOT NULL,
    `estado` VARCHAR(30) NOT NULL DEFAULT 'confirmada',
    `codigo_comprobante` VARCHAR(40) NULL,
    `motivo_cancelacion` VARCHAR(255) NULL,
    `created_at` TIMESTAMP NULL DEFAULT NULL,
    `updated_at` TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `reservas_codigo_comprobante_unique` (`codigo_comprobante`),
    KEY `reservas_cancha_id_foreign` (`cancha_id`),
    KEY `reservas_user_id_foreign` (`user_id`),
    CONSTRAINT `reservas_cancha_id_foreign`
        FOREIGN KEY (`cancha_id`) REFERENCES `canchas` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `reservas_user_id_foreign`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Facturas (registro complementario de facturación)
CREATE TABLE `facturas` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `precio` VARCHAR(255) NULL,
    `estadodepago` VARCHAR(255) NULL,
    `estado_pago` VARCHAR(30) NOT NULL DEFAULT 'pendiente',
    `metodo_pago` VARCHAR(50) NOT NULL DEFAULT 'efectivo',
    `metodo de pago` VARCHAR(255) NULL,
    `reserva_id` BIGINT UNSIGNED NULL,
    `created_at` TIMESTAMP NULL DEFAULT NULL,
    `updated_at` TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (`id`),
    KEY `facturas_reserva_id_foreign` (`reserva_id`),
    CONSTRAINT `facturas_reserva_id_foreign`
        FOREIGN KEY (`reserva_id`) REFERENCES `reservas` (`id`)
        ON DELETE SET NULL ON UPDATE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. Pagos (simulación de pasarela y conciliación administrativa)
CREATE TABLE `pagos` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `reserva_id` BIGINT UNSIGNED NOT NULL,
    `user_id` BIGINT UNSIGNED NULL,
    `monto` DECIMAL(10,2) NOT NULL,
    `metodo_pago` VARCHAR(50) NOT NULL,
    `estado` VARCHAR(30) NOT NULL DEFAULT 'Pendiente',
    `referencia_pago` VARCHAR(100) NULL,
    `codigo_transaccion` VARCHAR(60) NULL,
    `fecha_pago` TIMESTAMP NULL DEFAULT NULL,
    `created_at` TIMESTAMP NULL DEFAULT NULL,
    `updated_at` TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `pagos_codigo_transaccion_unique` (`codigo_transaccion`),
    KEY `pagos_reserva_id_foreign` (`reserva_id`),
    KEY `pagos_user_id_foreign` (`user_id`),
    KEY `pagos_estado_fecha_pago_index` (`estado`, `fecha_pago`),
    CONSTRAINT `pagos_reserva_id_foreign`
        FOREIGN KEY (`reserva_id`) REFERENCES `reservas` (`id`)
        ON DELETE CASCADE,
    CONSTRAINT `pagos_user_id_foreign`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. Códigos de verificación OTP (2FA login y recuperación de contraseña)
CREATE TABLE `verification_codes` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT UNSIGNED NOT NULL,
    `code` VARCHAR(6) NOT NULL,
    `type` ENUM('login_2fa','password_reset') NOT NULL,
    `expires_at` TIMESTAMP NOT NULL,
    `used` TINYINT(1) NOT NULL DEFAULT 0,
    `created_at` TIMESTAMP NULL DEFAULT NULL,
    `updated_at` TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (`id`),
    KEY `verification_codes_user_id_type_used_index` (`user_id`, `type`, `used`),
    CONSTRAINT `verification_codes_user_id_foreign`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. Tokens de acceso API (Laravel Sanctum)
CREATE TABLE `personal_access_tokens` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `tokenable_type` VARCHAR(255) NOT NULL,
    `tokenable_id` BIGINT UNSIGNED NOT NULL,
    `name` TEXT NOT NULL,
    `token` VARCHAR(64) NOT NULL,
    `abilities` TEXT NULL,
    `last_used_at` TIMESTAMP NULL DEFAULT NULL,
    `expires_at` TIMESTAMP NULL DEFAULT NULL,
    `created_at` TIMESTAMP NULL DEFAULT NULL,
    `updated_at` TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `personal_access_tokens_token_unique` (`token`),
    KEY `personal_access_tokens_tokenable_type_tokenable_id_index` (`tokenable_type`, `tokenable_id`),
    KEY `personal_access_tokens_expires_at_index` (`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. Sesiones Web (SESSION_DRIVER=database)
CREATE TABLE `sessions` (
    `id` VARCHAR(255) NOT NULL,
    `user_id` BIGINT UNSIGNED NULL,
    `ip_address` VARCHAR(45) NULL,
    `user_agent` TEXT NULL,
    `payload` LONGTEXT NOT NULL,
    `last_activity` INT NOT NULL,
    PRIMARY KEY (`id`),
    KEY `sessions_user_id_index` (`user_id`),
    KEY `sessions_last_activity_index` (`last_activity`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;
