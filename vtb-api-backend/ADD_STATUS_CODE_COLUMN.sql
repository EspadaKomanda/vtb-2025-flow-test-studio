-- Добавление колонки status_code в таблицу block_results
-- Эта колонка хранит HTTP статус код ответа для request блоков

ALTER TABLE block_results ADD COLUMN IF NOT EXISTS status_code INTEGER;

COMMENT ON COLUMN block_results.status_code IS 'HTTP status code для request блоков (200, 201, 404, и т.д.)';
