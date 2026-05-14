package com.support.tickets.service;

import com.support.tickets.model.FailedMessage;
import com.support.tickets.repository.FailedMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessagingService {

    private final JmsTemplate jmsTemplate;
    private final FailedMessageRepository failedMessageRepository;

    @Value("${app.queue.ticket-events}")
    private String ticketEventsQueue;

    @Value("${app.retry.max-attempts}")
    private int maxRetries;

    @Value("${app.retry.delay-ms}")
    private long retryDelayMs;

    /**
     * Sends a message with retry logic.
     * Generates a UUID correlation ID before sending and sets it as JMSCorrelationID.
     * This ID is returned to the caller and stored in the audit log.
     * The JMS listener reads the same correlation ID from the incoming message.
     */
    public String sendWithRetry(String payload) {
        // Generate our own tracking ID — reliable across all brokers
        String correlationId = "TKT-" + UUID.randomUUID();
        int attempt = 0;

        while (attempt < maxRetries) {
            try {
                jmsTemplate.convertAndSend(ticketEventsQueue, payload, message -> {
                    message.setJMSCorrelationID(correlationId);
                    return message;
                });
                log.info("Message sent | queue: {} | correlationId: {}", ticketEventsQueue, correlationId);
                return correlationId;

            } catch (Exception e) {
                attempt++;
                log.warn("Send failed. Attempt {}/{} | error: {}", attempt, maxRetries, e.getMessage());
                if (attempt < maxRetries) {
                    sleep(retryDelayMs);
                } else {
                    log.error("All retries exhausted. Saving failed message.");
                    saveFailedMessage(ticketEventsQueue, payload, e.getMessage(), attempt);
                }
            }
        }
        return null;
    }

    private void saveFailedMessage(String queue, String payload, String error, int retries) {
        FailedMessage failed = new FailedMessage();
        failed.setQueueName(queue);
        failed.setPayload(payload);
        failed.setErrorMessage(error);
        failed.setRetryCount(retries);
        failedMessageRepository.save(failed);
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}