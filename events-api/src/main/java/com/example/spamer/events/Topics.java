package com.example.spamer.events;

/**
 * Имена топиков Kafka. Одна точка правды для продюсеров и консьюмеров: опечатка в имени
 * топика превращается в ошибку компиляции, а не в молча потерянные сообщения.
 */
public final class Topics {

    /**
     * Состояние каталога сервисов. Ключ — id сервиса, топик compacted: в нём всегда есть
     * последняя версия каждого сервиса, поэтому новый консьюмер восстанавливает весь каталог,
     * прочитав топик с начала.
     */
    public static final String CATALOG_SERVICES = "catalog.services";

    /** Команды на возврат денег: dispatch-service → user-service. Ключ — id пользователя. */
    public static final String BILLING_REFUNDS = "billing.refunds";

    /** Уведомления о пользователях: создание, подписка. */
    public static final String NOTIFICATIONS_USERS = "notifications.users";
    /** Уведомления о деньгах: возвраты. */
    public static final String NOTIFICATIONS_BILLING = "notifications.billing";
    /** Уведомления о рассылках: отправлено, не доставлено. */
    public static final String NOTIFICATIONS_DISPATCH = "notifications.dispatch";
    /** Уведомления о файлах: загружен, удалён. */
    public static final String NOTIFICATIONS_FILES = "notifications.files";

    /** notification-service подписан на все топики уведомлений сразу. */
    public static final String NOTIFICATIONS_PATTERN = "notifications\\..*";

    private Topics() {
    }
}
