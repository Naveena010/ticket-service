package com.support.tickets;

import com.support.tickets.dto.TicketRequest;
import com.support.tickets.model.Ticket;
import com.support.tickets.repository.TicketRepository;
import com.support.tickets.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TicketServiceTest {

    @Mock private TicketRepository ticketRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private MessagingService messagingService;

    @InjectMocks private TicketService ticketService;

    private PriorityService priorityService = new PriorityService();

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        ticketService = new TicketService(ticketRepository, auditLogService, messagingService, priorityService);
    }

    @Test
    void testCreateTicket_PremiumCustomerGetsHighPriority() {
        TicketRequest request = new TicketRequest();
        request.setCustomerId(1L);
        request.setIssueType("BILLING");
        request.setDescription("Billing issue");
        request.setCustomerTier("PREMIUM");
        request.setSubmittedAt("2025-10-22T05:30:00Z");

        Ticket savedTicket = new Ticket();
        savedTicket.setId(1L);
        savedTicket.setPriority("HIGH");

        when(ticketRepository.save(any(Ticket.class))).thenReturn(savedTicket);

        Ticket result = ticketService.createTicket(request);

        assertEquals("HIGH", result.getPriority());
        verify(auditLogService).log(1L, "CREATED", "REST", null);
        verify(messagingService).sendWithRetry(anyString());
    }

    @Test
    void testCreateTicket_TechnicalIssueGetsHighPriority() {
        TicketRequest request = new TicketRequest();
        request.setCustomerId(2L);
        request.setIssueType("TECHNICAL");
        request.setDescription("Cannot login");
        request.setCustomerTier("BASIC");
        request.setSubmittedAt("2025-10-22T05:30:00Z");

        Ticket savedTicket = new Ticket();
        savedTicket.setId(2L);
        savedTicket.setPriority("HIGH");

        when(ticketRepository.save(any(Ticket.class))).thenReturn(savedTicket);

        Ticket result = ticketService.createTicket(request);

        assertEquals("HIGH", result.getPriority());
    }

    @Test
    void testGetTicket_NotFound() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());
        Optional<Ticket> result = ticketService.getTicket(99L);
        assertFalse(result.isPresent());
    }

    @Test
    void testCloseTicket_SetsStatusClosed() {
        Ticket ticket = new Ticket();
        ticket.setId(1L);
        ticket.setStatus("OPEN");
        ticket.setPriority("HIGH");

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any(Ticket.class))).thenReturn(ticket);

        ticketService.closeTicket(1L);

        assertEquals("CLOSED", ticket.getStatus());
        verify(auditLogService).log(1L, "CLOSED", "REST", null);
    }
}