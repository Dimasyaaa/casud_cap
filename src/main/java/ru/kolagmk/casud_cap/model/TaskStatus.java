// статус поручений
package ru.kolagmk.casud_cap.model;

public enum TaskStatus {
    NEW, // новая таска
    IN_PROGRESS, // таска в работе
    COMPLETED, // таска выполнена
    CANCELED, // таска отменена
    REASSIGNED // таска переадресована
}
