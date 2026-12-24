package com.example.spamer.dispatch.application.port.out;

import com.example.spamer.dispatch.domain.PendingRefund;

/**
 * Попросить user-service вернуть деньги. Метод возвращается, только когда запрос надёжно
 * принят (Kafka подтвердила запись); иначе бросает исключение, и возврат останется в очереди.
 */
public interface RefundRequester {

    void requestRefund(PendingRefund refund, String reason);
}
