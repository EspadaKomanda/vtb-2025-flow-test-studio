-- ====================================================================
-- SQL миграция: Добавление каскадного удаления для внешних ключей
-- ====================================================================
-- Этот скрипт обновляет внешние ключи, добавляя ON DELETE CASCADE
-- Запустите его ВРУЧНУЮ, если база данных уже существует
-- Если вы создаете базу с нуля - этот скрипт НЕ НУЖЕН (Hibernate создаст правильные FK)
-- ====================================================================

-- Подключитесь к базе данных:
-- psql -U postgres -d vtb_api_test

BEGIN;

-- ====================================================================
-- 1. Обновление FK для таблицы scenarios (project_id)
-- ====================================================================

-- Проверяем существующее имя FK (может отличаться)
-- SELECT conname FROM pg_constraint WHERE conrelid = 'scenarios'::regclass AND contype = 'f';

-- Удаляем старый FK (замените имя на актуальное из результата запроса выше)
ALTER TABLE scenarios
DROP CONSTRAINT IF EXISTS fk_scenarios_project_id;

ALTER TABLE scenarios
DROP CONSTRAINT IF EXISTS fk6j2tq8d1ji8xr6je2f5nawv53;

-- Создаем новый FK с ON DELETE CASCADE
ALTER TABLE scenarios
ADD CONSTRAINT fk_scenarios_project_id
FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE;

-- ====================================================================
-- 2. Обновление FK для таблицы runs (scenario_id)
-- ====================================================================

-- Проверяем существующее имя FK
-- SELECT conname FROM pg_constraint WHERE conrelid = 'runs'::regclass AND contype = 'f';

-- Удаляем старый FK
ALTER TABLE runs
DROP CONSTRAINT IF EXISTS fk_runs_scenario_id;

ALTER TABLE runs
DROP CONSTRAINT IF EXISTS fk3w8m9xs0t3bqhh0lhhxjvsjx9;

-- Создаем новый FK с ON DELETE CASCADE
ALTER TABLE runs
ADD CONSTRAINT fk_runs_scenario_id
FOREIGN KEY (scenario_id) REFERENCES scenarios(id) ON DELETE CASCADE;

-- ====================================================================
-- 3. Обновление FK для таблицы block_results (run_id)
-- ====================================================================

-- Проверяем существующее имя FK
-- SELECT conname FROM pg_constraint WHERE conrelid = 'block_results'::regclass AND contype = 'f';

-- Удаляем старый FK
ALTER TABLE block_results
DROP CONSTRAINT IF EXISTS fk_block_results_run_id;

ALTER TABLE block_results
DROP CONSTRAINT IF EXISTS fk8kx5j7h9d3m2n4p6q1r5s8t9u;

-- Создаем новый FK с ON DELETE CASCADE
ALTER TABLE block_results
ADD CONSTRAINT fk_block_results_run_id
FOREIGN KEY (run_id) REFERENCES runs(id) ON DELETE CASCADE;

COMMIT;

-- ====================================================================
-- Проверка результата:
-- ====================================================================
-- SELECT
--     tc.table_name,
--     kcu.column_name,
--     ccu.table_name AS foreign_table_name,
--     rc.delete_rule
-- FROM information_schema.table_constraints AS tc
-- JOIN information_schema.key_column_usage AS kcu
--   ON tc.constraint_name = kcu.constraint_name
-- JOIN information_schema.constraint_column_usage AS ccu
--   ON ccu.constraint_name = tc.constraint_name
-- JOIN information_schema.referential_constraints AS rc
--   ON rc.constraint_name = tc.constraint_name
-- WHERE tc.constraint_type = 'FOREIGN KEY'
--   AND tc.table_name IN ('scenarios', 'runs', 'block_results')
-- ORDER BY tc.table_name;
--
-- Ожидаемый результат:
-- scenarios      | project_id  | projects      | CASCADE
-- runs           | scenario_id | scenarios     | CASCADE
-- block_results  | run_id      | runs          | CASCADE
-- ====================================================================
