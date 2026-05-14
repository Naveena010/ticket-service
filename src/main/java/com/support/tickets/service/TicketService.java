package com.support.tickets.service;

import com.support.tickets.dto.TicketRequest;
import com.support.tickets.model.Ticket;
import com.support.tickets.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final AuditLogService auditLogService;
    private final MessagingService messagingService;
    private final PriorityService priorityService;

    // Create a new ticket
    public Ticket createTicket(TicketRequest request) {
        String computedPriority = priorityService.computePriority(
                request.getIssueType(),
                request.getCustomerTier()
        );

        Ticket ticket = new Ticket();
        ticket.setCustomerId(request.getCustomerId());
        ticket.setIssueType(request.getIssueType());
        ticket.setDescription(request.getDescription());
        ticket.setPriority(computedPriority);
        ticket.setStatus("OPEN");
        ticket.setSubmittedAt(LocalDateTime.parse(request.getSubmittedAt().replace("Z", "")));

        Ticket saved = ticketRepository.save(ticket);

        // Send event and capture the JMS message ID
        String event = buildEvent("CREATED", saved.getId(), saved.getPriority());
        String messageId = messagingService.sendWithRetry(event);

        // Pass message ID into audit log (now it will be populated, not null)
        auditLogService.log(saved.getId(), "CREATED", "REST", messageId);

        return saved;
    }

    // Update an existing ticket
    public Ticket updateTicket(Long id, TicketRequest request) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket not found: " + id));

        if (request.getDescription() != null) ticket.setDescription(request.getDescription());
        if (request.getPriority() != null) ticket.setPriority(request.getPriority());
        if (request.getIssueType() != null) ticket.setIssueType(request.getIssueType());

        Ticket updated = ticketRepository.save(ticket);

        String messageId = messagingService.sendWithRetry(buildEvent("UPDATED", updated.getId(), updated.getPriority()));
        auditLogService.log(updated.getId(), "UPDATED", "REST", messageId);

        return updated;
    }

    // Get ticket by ID
    public Optional<Ticket> getTicket(Long id) {
        return ticketRepository.findById(id);
    }

    // Get all tickets (optionally filter by status or priority)
    public List<Ticket> getAllTickets(String status, String priority) {
        if (status != null) return ticketRepository.findByStatus(status);
        if (priority != null) return ticketRepository.findByPriority(priority);
        return ticketRepository.findAll();
    }

    // Close/delete ticket
    public void closeTicket(Long id) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket not found: " + id));

        ticket.setStatus("CLOSED");
        ticketRepository.save(ticket);

        String messageId = messagingService.sendWithRetry(buildEvent("CLOSED", ticket.getId(), ticket.getPriority()));
        auditLogService.log(ticket.getId(), "CLOSED", "REST", messageId);
    }

    // Simple event string for ActiveMQ
    private String buildEvent(String action, Long ticketId, String priority) {
        return String.format("ACTION=%s|TICKET_ID=%d|PRIORITY=%s|TIME=%s",
                action, ticketId, priority, LocalDateTime.now());
    }
}