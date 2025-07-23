#!/bin/bash
set -e

# Silky Whisper Shop Docker Entrypoint Script

echo "Starting Silky Whisper Shop..."
echo "Profile: ${SPRING_PROFILES_ACTIVE:-dev}"
echo "Java Version: $(java -version 2>&1 | head -n 1)"

# Wait for database to be ready
if [ -n "$DATABASE_HOST" ]; then
    echo "Waiting for database at $DATABASE_HOST:${DATABASE_PORT:-5432}..."
    timeout 60 bash -c 'until printf "" 2>>/dev/null >>/dev/tcp/$0/$1; do sleep 1; done' $DATABASE_HOST ${DATABASE_PORT:-5432}
    echo "Database is ready!"
fi

# Wait for Redis to be ready
if [ -n "$REDIS_HOST" ]; then
    echo "Waiting for Redis at $REDIS_HOST:${REDIS_PORT:-6379}..."
    timeout 30 bash -c 'until printf "" 2>>/dev/null >>/dev/tcp/$0/$1; do sleep 1; done' $REDIS_HOST ${REDIS_PORT:-6379}
    echo "Redis is ready!"
fi

# Create directories if they don't exist
mkdir -p /app/logs /app/uploads

# Set proper permissions
chown -R appuser:appgroup /app/logs /app/uploads 2>/dev/null || true

# Export Java options
export JAVA_OPTS="${JAVA_OPTS} -Dspring.profiles.active=${SPRING_PROFILES_ACTIVE:-dev}"

echo "Starting application with command: $@"
exec "$@"