package com.support.tickets.messaging;

import com.support.tickets.service.AuditLogService;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TicketEventListener {

    private final AuditLogService auditLogService;

    @JmsListener(destination = "${app.queue.ticket-events}")
    public void onMessage(Message jmsMessage) {
        try {
            // Read the same correlation ID that was set in MessagingService before sending
            String correlationId = jmsMessage.getJMSCorrelationID();
            String body = ((TextMessage) jmsMessage).getText();

            log.info("Received event | correlationId: {} | body: {}", correlationId, body);

            String action      = extractValue(body, "ACTION");
            String ticketIdStr = extractValue(body, "TICKET_ID");
            Long ticketId      = ticketIdStr != null ? Long.parseLong(ticketIdStr) : null;

            // Now JMS audit log row will have the same ID as the REST row
            auditLogService.log(ticketId, action, "JMS", correlationId);

            notifySupportAgent(action, ticketId);

        } catch (Exception e) {
            log.error("Failed to process JMS message: {}", e.getMessage());
        }
    }

    private void notifySupportAgent(String action, Long ticketId) {
        log.info("Notifying support agent — Action: {}, TicketId: {}", action, ticketId);
    }

    private String extractValue(String message, String key) {
        for (String part : message.split("\\|")) {
            if (part.startsWith(key + "=")) {
                return part.split("=", 2)[1];
            }
        }
        return null;
    }
}