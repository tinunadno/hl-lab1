package com.example.spamer.file.adapter.out.persistence;

import com.example.spamer.file.application.port.out.FileMetadataRepository;
import com.example.spamer.file.domain.StoredFile;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JpaFileMetadataRepository implements FileMetadataRepository {

    private final StoredFileJpaRepository jpa;

    @Override
    public StoredFile save(StoredFile file) {
        return toDomain(jpa.save(toEntity(file)));
    }

    @Override
    public Optional<StoredFile> findById(UUID id) {
        return jpa.findById(id).map(JpaFileMetadataRepository::toDomain);
    }

    @Override
    public List<StoredFile> findPage(UUID ownerId, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "uploadedAt").and(Sort.by("id")));
        var rows = ownerId == null ? jpa.findAll(pageable) : jpa.findByOwnerId(ownerId, pageable);
        return rows.stream().map(JpaFileMetadataRepository::toDomain).toList();
    }

    @Override
    public long count(UUID ownerId) {
        return ownerId == null ? jpa.count() : jpa.countByOwnerId(ownerId);
    }

    @Override
    public void deleteById(UUID id) {
        jpa.deleteById(id);
    }

    static StoredFileJpaEntity toEntity(StoredFile f) {
        StoredFileJpaEntity e = new StoredFileJpaEntity();
        e.setId(f.id());
        e.setOwnerId(f.ownerId());
        e.setOriginalName(f.originalName());
        e.setContentType(f.contentType());
        e.setSize(f.size());
        e.setChecksum(f.checksum());
        e.setObjectKey(f.objectKey());
        e.setUploadedAt(f.uploadedAt());
        return e;
    }

    static StoredFile toDomain(StoredFileJpaEntity e) {
        return StoredFile.restore(e.getId(), e.getOwnerId(), e.getOriginalName(), e.getContentType(),
                e.getSize(), e.getChecksum(), e.getObjectKey(), e.getUploadedAt());
    }
}
