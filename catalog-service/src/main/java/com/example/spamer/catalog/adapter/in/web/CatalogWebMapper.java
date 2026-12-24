package com.example.spamer.catalog.adapter.in.web;

import com.example.spamer.catalog.adapter.in.web.dto.CreateServiceRequest;
import com.example.spamer.catalog.adapter.in.web.dto.PatchServiceRequest;
import com.example.spamer.catalog.adapter.in.web.dto.ServiceResponse;
import com.example.spamer.catalog.application.port.in.CreateEntryCommand;
import com.example.spamer.catalog.application.port.in.PatchEntryCommand;
import com.example.spamer.catalog.domain.CatalogEntry;

/** HTTP-модели ↔ команды и доменная модель. */
final class CatalogWebMapper {

    private CatalogWebMapper() {
    }

    static ServiceResponse toResponse(CatalogEntry e) {
        return new ServiceResponse(e.id(), e.name(), e.description(), e.pricePerMessage(), e.active());
    }

    static CreateEntryCommand toCommand(CreateServiceRequest r) {
        return new CreateEntryCommand(r.name(), r.description(), r.pricePerMessage(), r.active());
    }

    static PatchEntryCommand toCommand(PatchServiceRequest r) {
        return new PatchEntryCommand(r.name(), r.description(), r.pricePerMessage(), r.active());
    }
}
