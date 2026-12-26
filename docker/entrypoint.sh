#!/usr/bin/env bash
set -euo pipefail

PORT="${PORT:-10000}"

# Ajusta Apache al puerto dinámico inyectado por Render ($PORT)
sed -ri "s/Listen 80/Listen ${PORT}/g" /etc/apache2/ports.conf
sed -ri "s/<VirtualHost \*:80>/<VirtualHost *:${PORT}>/g" /etc/apache2/sites-available/000-default.conf

# Asegura directorios de escritura requeridos por Laravel
mkdir -p \
    storage/framework/cache/data \
    storage/framework/sessions \
    storage/framework/views \
    storage/logs \
    bootstrap/cache

chown -R www-data:www-data storage bootstrap/cache
chmod -R ug+rwx storage bootstrap/cache

# Regenera cachés de Laravel con las variables de entorno de Render (sin tocar BD de forma destructiva)
php artisan package:discover --ansi || true
php artisan config:clear
php artisan route:clear
php artisan view:clear

if [ "${RUN_MIGRATIONS:-false}" = "true" ]; then
    php artisan migrate --force --no-interaction
fi

exec apache2-foreground
