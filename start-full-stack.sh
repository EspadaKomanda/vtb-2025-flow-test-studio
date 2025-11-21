#!/bin/bash

echo "🚀 Starting Flow Test Studio - Full Stack"
echo "=========================================="
echo ""

# Цвета для вывода
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

# Функция для вывода с цветом
print_info() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

print_warn() {
    echo -e "${YELLOW}[WARN]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# Проверка требований
print_info "Checking requirements..."

# Проверка Docker
if ! command -v docker &> /dev/null; then
    print_error "Docker is not installed. Please install Docker first."
    exit 1
fi

# Проверка Java
if ! command -v java &> /dev/null; then
    print_error "Java is not installed. Please install Java 17+ first."
    exit 1
fi

# Проверка Maven
if ! command -v mvn &> /dev/null; then
    print_error "Maven is not installed. Please install Maven first."
    exit 1
fi

# Проверка Node.js
if ! command -v node &> /dev/null; then
    print_error "Node.js is not installed. Please install Node.js 18+ first."
    exit 1
fi

print_info "All requirements satisfied ✓"
echo ""

# Шаг 1: Backend setup
print_info "Step 1: Setting up Backend..."
cd vtb-api-backend

# Проверка .env
if [ ! -f .env ]; then
    print_warn ".env file not found. Creating from .env.example..."
    cp .env.example .env
    print_warn "⚠️  Please edit vtb-api-backend/.env and add your CHATGPT_API_KEY"
    print_warn "    (Press Enter to continue without API key, or Ctrl+C to exit and configure)"
    read
fi

# Запуск PostgreSQL
print_info "Starting PostgreSQL..."
docker-compose up -d postgres

# Ожидание запуска PostgreSQL
print_info "Waiting for PostgreSQL to be ready..."
sleep 10

# Загрузка переменных окружения
export $(cat .env | grep -v '^#' | xargs)

print_info "Backend setup complete ✓"
echo ""

# Шаг 2: Frontend setup
print_info "Step 2: Setting up Frontend..."
cd ../front

# Проверка node_modules
if [ ! -d "node_modules" ]; then
    print_info "Installing frontend dependencies (this may take a while)..."
    npm install
fi

# Проверка что API_MODE=real
if grep -q "NEXT_PUBLIC_API_MODE=mock" .env.local; then
    print_warn "Frontend is in MOCK mode. Switching to REAL mode..."
    sed -i '' 's/NEXT_PUBLIC_API_MODE=mock/NEXT_PUBLIC_API_MODE=real/' .env.local 2>/dev/null || \
    sed -i 's/NEXT_PUBLIC_API_MODE=mock/NEXT_PUBLIC_API_MODE=real/' .env.local
fi

print_info "Frontend setup complete ✓"
echo ""

# Шаг 3: Запуск приложений
print_info "Step 3: Starting applications..."
echo ""

print_info "📦 Backend will start on: http://localhost:8080"
print_info "📦 Swagger UI: http://localhost:8080/swagger-ui.html"
print_info "🌐 Frontend will start on: http://localhost:3000"
print_info "🗄️  pgAdmin: http://localhost:5050 (admin@example.com / admin)"
echo ""

# Возврат в корень
cd ..

# Запуск Backend в фоне
print_info "Starting Backend (this may take 30-60 seconds)..."
cd vtb-api-backend
mvn spring-boot:run > ../backend.log 2>&1 &
BACKEND_PID=$!
cd ..

# Ждем пока Backend запустится
print_info "Waiting for Backend to start..."
for i in {1..60}; do
    if curl -s http://localhost:8080/actuator/health > /dev/null 2>&1; then
        print_info "Backend is ready ✓"
        break
    fi
    if [ $i -eq 60 ]; then
        print_error "Backend failed to start. Check backend.log for details."
        kill $BACKEND_PID 2>/dev/null
        exit 1
    fi
    sleep 2
done

echo ""

# Запуск Frontend
print_info "Starting Frontend..."
cd front
npm run dev > ../frontend.log 2>&1 &
FRONTEND_PID=$!
cd ..

# Ждем пока Frontend запустится
print_info "Waiting for Frontend to start..."
sleep 10

echo ""
echo "=========================================="
print_info "✨ Flow Test Studio is ready!"
echo "=========================================="
echo ""
echo "Frontend:   http://localhost:3000"
echo "Backend:    http://localhost:8080"
echo "Swagger UI: http://localhost:8080/swagger-ui.html"
echo "pgAdmin:    http://localhost:5050"
echo ""
echo "Backend PID:  $BACKEND_PID"
echo "Frontend PID: $FRONTEND_PID"
echo ""
echo "To view logs:"
echo "  Backend:  tail -f backend.log"
echo "  Frontend: tail -f frontend.log"
echo ""
echo "To stop:"
echo "  kill $BACKEND_PID $FRONTEND_PID"
echo "  cd vtb-api-backend && docker-compose down"
echo ""
print_info "Press Ctrl+C to stop all services"
echo ""

# Ожидание сигнала остановки
trap "echo ''; print_info 'Stopping services...'; kill $BACKEND_PID $FRONTEND_PID 2>/dev/null; cd vtb-api-backend && docker-compose down; print_info 'Services stopped ✓'; exit 0" SIGINT SIGTERM

# Держим скрипт запущенным
wait
