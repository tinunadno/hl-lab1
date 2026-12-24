package com.example.spamer.dispatch.adapter.in.web;

import com.example.spamer.dispatch.adapter.in.web.dto.CreateProxyRequest;
import com.example.spamer.dispatch.adapter.in.web.dto.PatchProxyRequest;
import com.example.spamer.dispatch.adapter.in.web.dto.ProxyResponse;
import com.example.spamer.dispatch.application.port.in.ManageProxiesUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Пулом прокси занимаются только супервайзер и оператор закупок; клиентам он недоступен. */
@RestController
@RequestMapping("/api/v1/proxy")
@Validated
@PreAuthorize("hasAnyRole('SUPERVISOR', 'BUY_OPERATOR')")
@RequiredArgsConstructor
public class ProxyController {

    private final ManageProxiesUseCase service;

    @PostMapping
    public ResponseEntity<ProxyResponse> create(@Valid @RequestBody CreateProxyRequest req) {
        ProxyResponse created = DispatchWebMapper.toResponse(service.create(DispatchWebMapper.toCommand(req)));
        return ResponseEntity.created(URI.create("/api/v1/proxy/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProxyResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(DispatchWebMapper.toResponse(service.get(id)));
    }

    @GetMapping
    public ResponseEntity<List<ProxyResponse>> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(service.count()))
                .body(service.list(page, size).stream().map(DispatchWebMapper::toResponse).toList());
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProxyResponse> replace(
            @PathVariable UUID id, @Valid @RequestBody CreateProxyRequest req) {
        return ResponseEntity.ok(DispatchWebMapper.toResponse(service.replace(id, DispatchWebMapper.toCommand(req))));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ProxyResponse> patch(
            @PathVariable UUID id, @Valid @RequestBody PatchProxyRequest req) {
        return ResponseEntity.ok(DispatchWebMapper.toResponse(service.patch(id, DispatchWebMapper.toCommand(req))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
