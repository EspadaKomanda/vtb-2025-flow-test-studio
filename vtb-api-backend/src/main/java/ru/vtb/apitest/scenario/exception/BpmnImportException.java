package ru.vtb.apitest.scenario.exception;

/**
 * Исключение при импорте BPMN диаграммы
 * Выбрасывается когда BPMN файл невалиден, содержит неподдерживаемые элементы
 * или не может быть преобразован в сценарий
 */
public class BpmnImportException extends RuntimeException {

    public BpmnImportException(String message) {
        super(message);
    }

    public BpmnImportException(String message, Throwable cause) {
        super(message, cause);
    }
}
