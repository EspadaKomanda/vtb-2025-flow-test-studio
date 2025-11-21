#!/bin/bash

echo "🛑 Stopping Flow Test Studio services..."

# Остановить Backend (Spring Boot)
echo "Stopping Backend..."
pkill -f "spring-boot:run" 2>/dev/null

# Остановить Frontend (Next.js)
echo "Stopping Frontend..."
pkill -f "next-server" 2>/dev/null
pkill -f "npm run dev" 2>/dev/null

# Остановить PostgreSQL
echo "Stopping PostgreSQL..."
cd vtb-api-backend 2>/dev/null && docker-compose down 2>/dev/null
cd .. 2>/dev/null

echo "✓ All services stopped"
