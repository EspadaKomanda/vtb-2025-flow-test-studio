#!/bin/bash

echo "🚀 Starting VTB API Test Backend..."

# Проверяем наличие .env файла
if [ ! -f .env ]; then
    echo "⚠️  .env file not found. Creating from .env.example..."
    cp .env.example .env
    echo "⚠️  Please edit .env file with your configuration!"
    exit 1
fi

# Загружаем переменные окружения
export $(cat .env | grep -v '^#' | xargs)

# Запускаем PostgreSQL через Docker
echo "🐘 Starting PostgreSQL..."
docker-compose up -d postgres

# Ждем пока PostgreSQL запустится
echo "⏳ Waiting for PostgreSQL to be ready..."
sleep 5

# Запускаем приложение
echo "🎯 Starting Spring Boot application..."
mvn spring-boot:run
