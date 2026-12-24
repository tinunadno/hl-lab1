package com.example.spamer.file.adapter.in.web;

import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.file.adapter.in.web.dto.FileResponse;
import com.example.spamer.file.application.port.in.DeleteFileUseCase;
import com.example.spamer.file.application.port.in.QueryFilesUseCase;
import com.example.spamer.file.application.port.in.QueryFilesUseCase.FileContent;
import com.example.spamer.file.application.port.in.UploadFileUseCase;
import com.example.spamer.file.application.port.in.UploadFileUseCase.UploadCommand;
import com.example.spamer.file.domain.StoredFile;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/files")
@Validated
@RequiredArgsConstructor
public class FileController {

    private final UploadFileUseCase uploads;
    private final QueryFilesUseCase queries;
    private final DeleteFileUseCase deletions;

    /** Загрузка multipart-полем {@code file}. Супервайзер может загрузить файл за другого через {@code ownerId}. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileResponse> upload(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) UUID ownerId,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) throws IOException {
        StoredFile stored;
        try (InputStream in = file.getInputStream()) {
            stored = uploads.upload(new UploadCommand(ownerId, file.getOriginalFilename(),
                    file.getContentType(), file.getSize(), in), CurrentUser.from(jwt));
        }
        return ResponseEntity.created(URI.create("/api/v1/files/" + stored.id())).body(toResponse(stored));
    }

    @GetMapping
    public ResponseEntity<List<FileResponse>> list(
            @RequestParam(required = false) UUID ownerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        CurrentUser actor = CurrentUser.from(jwt);
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(queries.count(ownerId, actor)))
                .body(queries.list(ownerId, page, size, actor).stream().map(FileController::toResponse).toList());
    }

    @GetMapping("/{id}")
    public FileResponse get(@PathVariable UUID id, @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return toResponse(queries.get(id, CurrentUser.from(jwt)));
    }

    /** Содержимое потоком: файл не загружается в память сервиса целиком. */
    @GetMapping("/{id}/content")
    public ResponseEntity<InputStreamResource> content(
            @PathVariable UUID id, @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        FileContent content = queries.download(id, CurrentUser.from(jwt));
        StoredFile meta = content.meta();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(meta.contentType()))
                .contentLength(meta.size())
                .eTag("\"" + meta.checksum() + "\"")
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(meta.originalName(), java.nio.charset.StandardCharsets.UTF_8)
                        .build().toString())
                .body(new InputStreamResource(content.stream()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id, @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        deletions.delete(id, CurrentUser.from(jwt));
        return ResponseEntity.noContent().build();
    }

    static FileResponse toResponse(StoredFile f) {
        return new FileResponse(f.id(), f.ownerId(), f.originalName(), f.contentType(), f.size(),
                f.checksum(), f.uploadedAt());
    }
}
