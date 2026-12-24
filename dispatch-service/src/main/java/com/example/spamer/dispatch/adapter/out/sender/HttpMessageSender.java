package com.example.spamer.dispatch.adapter.out.sender;

import com.example.spamer.dispatch.application.port.out.MessageSender;
import com.example.spamer.dispatch.domain.Delivery;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;


/**
 * HTTP-доставка на тестовый приёмник. Адрес берётся только из конфигурации оператора
 * ({@code spamer.sender.target-url}): тело запроса не может выбрать, куда пойдёт соединение.
 */
@Component
@RequiredArgsConstructor
public class HttpMessageSender implements MessageSender {

    private static final Logger log = LoggerFactory.getLogger(HttpMessageSender.class);

    private final RestClient client;
    private final Environment env;

    @Override
    public String target() {
        return env.getProperty("spamer.sender.target-url");
    }

    @Override
    public Delivery send(String contact, String body, int index) {
        String target = target();
        long started = System.currentTimeMillis();
        try {
            ResponseEntity<String> resp = client.post()
                    .uri(target)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "contact", contact,
                            "message", body == null ? "" : body,
                            "index", index))
                    .retrieve()
                    .toEntity(String.class);
            long ms = System.currentTimeMillis() - started;
            log.info("sent #{} to {} -> HTTP {} ({}ms)",
                    index, target, resp.getStatusCode().value(), ms);
            return new Delivery(
                    resp.getStatusCode().value(),
                    resp.getStatusCode().is2xxSuccessful(),
                    snippet(resp.getBody()),
                    ms);
        } catch (RestClientResponseException e) {

            long ms = System.currentTimeMillis() - started;
            log.warn("sent #{} to {} -> HTTP {}", index, target, e.getStatusCode().value());
            return new Delivery(
                    e.getStatusCode().value(), false, snippet(e.getResponseBodyAsString()), ms);
        } catch (Exception e) {

            long ms = System.currentTimeMillis() - started;
            log.warn("send #{} to {} failed: {}", index, target, e.getMessage());
            return new Delivery(0, false, e.getMessage(), ms);
        }
    }

    private static String snippet(String s) {
        if (s == null) {
            return null;
        }
        String flat = s.replaceAll("\\s+", " ").trim();
        return flat.length() > 200 ? flat.substring(0, 200) : flat;
    }
}
