package ru.vtb.apitest.ai.dto;

import lombok.*;

/**
 * DTO для отслеживания прогресса AI-генерации
 * Используется для WebSocket уведомлений
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiProgressDto {

    /**
     * Тип события прогресса
     */
    private ProgressType type;

    /**
     * ID задачи (например, projectId или sessionId)
     */
    private String taskId;

    /**
     * Текущий шаг процесса
     */
    private String currentStep;

    /**
     * Описание текущего действия
     */
    private String message;

    /**
     * Процент выполнения (0-100)
     */
    private Integer percentage;

    /**
     * Текущий элемент
     */
    private Integer current;

    /**
     * Всего элементов
     */
    private Integer total;

    /**
     * Количество попыток (для retry)
     */
    private Integer attempt;

    /**
     * Максимальное количество попыток
     */
    private Integer maxAttempts;

    /**
     * Статус выполнения
     */
    private Status status;

    /**
     * Детали ошибки (если есть)
     */
    private String errorDetails;

    public enum ProgressType {
        STARTED,           // Процесс начался
        STEP_STARTED,      // Начался новый шаг
        STEP_PROGRESS,     // Прогресс в рамках шага
        STEP_COMPLETED,    // Шаг завершен
        RETRY_ATTEMPT,     // Попытка повторного запроса
        RETRY_FAILED,      // Retry не удался
        COMPLETED,         // Процесс успешно завершен
        FAILED             // Процесс провалился
    }

    public enum Status {
        RUNNING,
        RETRYING,
        SUCCESS,
        ERROR
    }

    /**
     * Создать сообщение о начале процесса
     */
    public static AiProgressDto started(String taskId, String message) {
        return AiProgressDto.builder()
                .type(ProgressType.STARTED)
                .taskId(taskId)
                .message(message)
                .status(Status.RUNNING)
                .percentage(0)
                .build();
    }

    /**
     * Создать сообщение о начале шага
     */
    public static AiProgressDto stepStarted(String taskId, String step, String message) {
        return AiProgressDto.builder()
                .type(ProgressType.STEP_STARTED)
                .taskId(taskId)
                .currentStep(step)
                .message(message)
                .status(Status.RUNNING)
                .build();
    }

    /**
     * Создать сообщение о прогрессе
     */
    public static AiProgressDto progress(String taskId, String step, int current, int total, String message) {
        int percentage = total > 0 ? (current * 100) / total : 0;
        return AiProgressDto.builder()
                .type(ProgressType.STEP_PROGRESS)
                .taskId(taskId)
                .currentStep(step)
                .message(message)
                .current(current)
                .total(total)
                .percentage(percentage)
                .status(Status.RUNNING)
                .build();
    }

    /**
     * Создать сообщение о retry попытке
     */
    public static AiProgressDto retryAttempt(String taskId, String step, int attempt, int maxAttempts, String reason) {
        return AiProgressDto.builder()
                .type(ProgressType.RETRY_ATTEMPT)
                .taskId(taskId)
                .currentStep(step)
                .message("Повторная попытка " + attempt + "/" + maxAttempts + ": " + reason)
                .attempt(attempt)
                .maxAttempts(maxAttempts)
                .status(Status.RETRYING)
                .build();
    }

    /**
     * Создать сообщение об успешном завершении
     */
    public static AiProgressDto completed(String taskId, String message) {
        return AiProgressDto.builder()
                .type(ProgressType.COMPLETED)
                .taskId(taskId)
                .message(message)
                .percentage(100)
                .status(Status.SUCCESS)
                .build();
    }

    /**
     * Создать сообщение об ошибке
     */
    public static AiProgressDto failed(String taskId, String message, String errorDetails) {
        return AiProgressDto.builder()
                .type(ProgressType.FAILED)
                .taskId(taskId)
                .message(message)
                .errorDetails(errorDetails)
                .status(Status.ERROR)
                .build();
    }
}
