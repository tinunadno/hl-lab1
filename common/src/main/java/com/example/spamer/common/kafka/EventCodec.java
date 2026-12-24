package com.example.spamer.common.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Перевод событий в JSON и обратно. В Kafka лежит обычный JSON без служебных заголовков с
 * именем Java-класса, поэтому продюсер и консьюмер связаны только форматом из {@code events-api}.
 */
public class EventCodec {

    private final ObjectMapper json;

    public EventCodec(ObjectMapper json) {
        this.json = json;
    }

    public String write(Object event) {
        try {
            return json.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Cannot serialize event " + event, e);
        }
    }

    public <T> T read(String payload, Class<T> type) {
        try {
            return json.readValue(payload, type);
        } catch (JsonProcessingException e) {
            throw new MalformedEventException(type.getSimpleName(), e);
        }
    }

    /** Сообщение нельзя разобрать: повторять его бесполезно. */
    public static class MalformedEventException extends RuntimeException {

        public MalformedEventException(String type, Throwable cause) {
            super("Malformed " + type + " event: " + cause.getMessage(), cause);
        }
    }
}
