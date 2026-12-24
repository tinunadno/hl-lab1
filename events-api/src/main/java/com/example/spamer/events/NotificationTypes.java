package com.example.spamer.events;

/**
 * Типы уведомлений. Это строки, а не enum: если продюсер добавит новый тип раньше, чем
 * обновится notification-service, сообщение всё равно прочитается и сохранится.
 */
public final class NotificationTypes {

    public static final String USER_CREATED = "USER_CREATED";
    public static final String SUBSCRIPTION_CREATED = "SUBSCRIPTION_CREATED";
    public static final String BALANCE_REFUNDED = "BALANCE_REFUNDED";
    public static final String SPAM_SENT = "SPAM_SENT";
    public static final String SPAM_FAILED = "SPAM_FAILED";
    public static final String FILE_UPLOADED = "FILE_UPLOADED";
    public static final String FILE_DELETED = "FILE_DELETED";

    private NotificationTypes() {
    }
}
