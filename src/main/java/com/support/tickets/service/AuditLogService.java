package com.support.tickets.service;

import com.support.tickets.model.TicketAuditLog;
import com.support.tickets.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public void log(Long ticketId, String action, String source, String messageId) {
        TicketAuditLog log = new TicketAuditLog();
        log.setTicketId(ticketId);
        log.setAction(action);
        log.setSource(source);
        log.setMessageId(messageId);
        log.setTimestamp(LocalDateTime.now());
        auditLogRepository.save(log);
    }
}