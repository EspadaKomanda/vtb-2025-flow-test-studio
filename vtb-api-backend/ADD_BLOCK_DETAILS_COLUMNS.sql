-- Добавление детальной информации о блоках в таблицу block_results
-- Эти колонки хранят полную информацию о запросе и выполнении блока
--
-- ВАЖНО: Запустите этот скрипт если старые прогоны не открываются
-- Это добавит новые колонки в существующую таблицу

-- Название блока
ALTER TABLE block_results ADD COLUMN IF NOT EXISTS block_name VARCHAR(255);

-- Тип блока (request, validator)
ALTER TABLE block_results ADD COLUMN IF NOT EXISTS block_type VARCHAR(50);

-- HTTP метод (для request блоков)
ALTER TABLE block_results ADD COLUMN IF NOT EXISTS method VARCHAR(10);

-- URL запроса (для request блоков)
ALTER TABLE block_results ADD COLUMN IF NOT EXISTS url TEXT;

-- Headers запроса (для request блоков)
ALTER TABLE block_results ADD COLUMN IF NOT EXISTS headers JSONB;

-- Payload запроса (для request блоков)
ALTER TABLE block_results ADD COLUMN IF NOT EXISTS payload JSONB;

-- Время выполнения в миллисекундах
ALTER TABLE block_results ADD COLUMN IF NOT EXISTS execution_time_ms BIGINT;

-- Комментарии для понимания
COMMENT ON COLUMN block_results.block_name IS 'Название блока из сценария';
COMMENT ON COLUMN block_results.block_type IS 'Тип блока: request или validator';
COMMENT ON COLUMN block_results.method IS 'HTTP метод запроса: GET, POST, PUT, PATCH, DELETE';
COMMENT ON COLUMN block_results.url IS 'URL запроса';
COMMENT ON COLUMN block_results.headers IS 'HTTP заголовки запроса в формате JSON';
COMMENT ON COLUMN block_results.payload IS 'Тело запроса (payload) в формате JSON';
COMMENT ON COLUMN block_results.execution_time_ms IS 'Время выполнения блока в миллисекундах';

-- Индексы для улучшения производительности
CREATE INDEX IF NOT EXISTS idx_block_results_block_type ON block_results(block_type);
CREATE INDEX IF NOT EXISTS idx_block_results_method ON block_results(method);
