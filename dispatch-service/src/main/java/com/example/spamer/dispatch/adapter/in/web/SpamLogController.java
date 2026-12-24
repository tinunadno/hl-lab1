package com.example.spamer.dispatch.adapter.in.web;

import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.dispatch.adapter.in.web.dto.CreateSpamLogRequest;
import com.example.spamer.dispatch.adapter.in.web.dto.CursorPage;
import com.example.spamer.dispatch.adapter.in.web.dto.PatchSpamLogRequest;
import com.example.spamer.dispatch.adapter.in.web.dto.SpamLogResponse;
import com.example.spamer.dispatch.application.port.in.ManageSpamLogUseCase;
import com.example.spamer.dispatch.application.port.in.ManageSpamLogUseCase.FeedPage;
import com.example.spamer.dispatch.domain.SpamLog;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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

@RestController
@RequestMapping("/api/v1/spam-log")
@Validated
@RequiredArgsConstructor
public class SpamLogController {

    /** Журнал читают супервайзер (весь) и клиенты (только свои записи). */
    static final String CAN_READ = "hasAnyRole('SUPERVISOR', 'USER_PRO', 'USER_FREE')";
    /** Ручное редактирование журнала только у супервайзера. */
    static final String CAN_EDIT = "hasRole('SUPERVISOR')";

    private final ManageSpamLogUseCase service;

    @PostMapping
    @PreAuthorize(CAN_EDIT)
    public ResponseEntity<SpamLogResponse> create(@Valid @RequestBody CreateSpamLogRequest req) {
        SpamLogResponse created = DispatchWebMapper.toResponse(service.create(DispatchWebMapper.toCommand(req)));
        return ResponseEntity.created(URI.create("/api/v1/spam-log/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    @PreAuthorize(CAN_READ)
    public ResponseEntity<SpamLogResponse> get(
            @PathVariable UUID id, @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(DispatchWebMapper.toResponse(service.get(id, CurrentUser.from(jwt))));
    }

    @GetMapping
    @PreAuthorize(CAN_READ)
    public ResponseEntity<List<SpamLogResponse>> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        CurrentUser actor = CurrentUser.from(jwt);
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(service.count(actor)))
                .body(service.list(page, size, actor).stream().map(DispatchWebMapper::toResponse).toList());
    }


    @GetMapping("/feed")
    @PreAuthorize(CAN_READ)
    public ResponseEntity<CursorPage<SpamLogResponse>> feed(
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        FeedPage<SpamLog> page = service.feed(cursor, size, CurrentUser.from(jwt));
        return ResponseEntity.ok(new CursorPage<>(
                page.items().stream().map(DispatchWebMapper::toResponse).toList(), page.nextCursor()));
    }

    @PutMapping("/{id}")
    @PreAuthorize(CAN_EDIT)
    public ResponseEntity<SpamLogResponse> replace(
            @PathVariable UUID id, @Valid @RequestBody CreateSpamLogRequest req) {
        return ResponseEntity.ok(DispatchWebMapper.toResponse(service.replace(id, DispatchWebMapper.toCommand(req))));
    }

    @PatchMapping("/{id}")
    @PreAuthorize(CAN_EDIT)
    public ResponseEntity<SpamLogResponse> patch(
            @PathVariable UUID id, @Valid @RequestBody PatchSpamLogRequest req) {
        return ResponseEntity.ok(DispatchWebMapper.toResponse(service.patch(id, DispatchWebMapper.toCommand(req))));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(CAN_EDIT)
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
