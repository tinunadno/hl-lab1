package com.example.spamer.dispatch.adapter.in.web;

import com.example.spamer.dispatch.adapter.in.web.dto.CreateProxyRequest;
import com.example.spamer.dispatch.adapter.in.web.dto.CreateSpamLogRequest;
import com.example.spamer.dispatch.adapter.in.web.dto.PatchProxyRequest;
import com.example.spamer.dispatch.adapter.in.web.dto.PatchSpamLogRequest;
import com.example.spamer.dispatch.adapter.in.web.dto.ProxyResponse;
import com.example.spamer.dispatch.adapter.in.web.dto.SpamLogResponse;
import com.example.spamer.dispatch.adapter.in.web.dto.SpamSendRequest;
import com.example.spamer.dispatch.adapter.in.web.dto.SpamSendResponse;
import com.example.spamer.dispatch.application.port.in.ManageProxiesUseCase.PatchProxyCommand;
import com.example.spamer.dispatch.application.port.in.ManageProxiesUseCase.ProxyCommand;
import com.example.spamer.dispatch.application.port.in.ManageSpamLogUseCase.PatchSpamLogCommand;
import com.example.spamer.dispatch.application.port.in.ManageSpamLogUseCase.SpamLogCommand;
import com.example.spamer.dispatch.application.port.in.SendSpamUseCase.SendCommand;
import com.example.spamer.dispatch.application.port.in.SendSpamUseCase.SendResult;
import com.example.spamer.dispatch.domain.Proxy;
import com.example.spamer.dispatch.domain.SpamLog;

/** HTTP-модели ↔ команды и доменная модель. */
final class DispatchWebMapper {

    private DispatchWebMapper() {
    }

    static SendCommand toCommand(SpamSendRequest r) {
        return new SendCommand(r.userId(), r.serviceId(), r.victimContact(), r.messageBody(), r.messageCount());
    }

    static SpamSendResponse toResponse(SendResult r) {
        return new SpamSendResponse(r.spamLogId(), r.status(), r.charged(), r.remainingBalance(),
                r.delivered(), r.target(), r.lastHttpStatus());
    }

    static ProxyCommand toCommand(CreateProxyRequest r) {
        return new ProxyCommand(r.host(), r.port(), r.protocol(), r.country(), r.status(), r.providerId());
    }

    static PatchProxyCommand toCommand(PatchProxyRequest r) {
        return new PatchProxyCommand(r.host(), r.port(), r.protocol(), r.country(), r.status(), r.providerId());
    }

    static ProxyResponse toResponse(Proxy p) {
        return new ProxyResponse(p.id(), p.host(), p.port(), p.protocol(), p.country(), p.status(),
                p.providerId());
    }

    static SpamLogCommand toCommand(CreateSpamLogRequest r) {
        return new SpamLogCommand(r.userId(), r.victimContact(), r.messageBody(), r.status());
    }

    static PatchSpamLogCommand toCommand(PatchSpamLogRequest r) {
        return new PatchSpamLogCommand(r.victimContact(), r.messageBody(), r.status());
    }

    static SpamLogResponse toResponse(SpamLog l) {
        return new SpamLogResponse(l.id(), l.userId(), l.victimContact(), l.messageBody(), l.status(),
                l.sentAt(), l.proxyIds());
    }
}
