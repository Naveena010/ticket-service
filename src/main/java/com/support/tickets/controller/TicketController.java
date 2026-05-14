package com.support.tickets.controller;

import com.support.tickets.dto.TicketRequest;
import com.support.tickets.model.Ticket;
import com.support.tickets.service.TicketService;
import com.support.tickets.validation.XsdValidator;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Unmarshaller;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.StringReader;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;
    private final XsdValidator xsdValidator;

    // POST /tickets — submit new ticket (XML input)
    @PostMapping(consumes = MediaType.APPLICATION_XML_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> createTicket(@RequestBody String xmlBody) {
        // Step 1: Validate XML against XSD
        String validationError = xsdValidator.validate(xmlBody);
        if (validationError != null) {
            return ResponseEntity.badRequest().body(validationError);
        }

        // Step 2: Parse XML to DTO
        TicketRequest request = parseXml(xmlBody);
        if (request == null) {
            return ResponseEntity.badRequest().body("Failed to parse XML");
        }

        Ticket created = ticketService.createTicket(request);
        return ResponseEntity.ok(created);
    }

    // PUT /tickets/{id} — update ticket (XML input)
    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_XML_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> updateTicket(@PathVariable Long id, @RequestBody String xmlBody) {
        String validationError = xsdValidator.validate(xmlBody);
        if (validationError != null) {
            return ResponseEntity.badRequest().body(validationError);
        }

        TicketRequest request = parseXml(xmlBody);
        if (request == null) {
            return ResponseEntity.badRequest().body("Failed to parse XML");
        }

        try {
            Ticket updated = ticketService.updateTicket(id, request);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // GET /tickets/{id} — get ticket by ID
    @GetMapping("/{id}")
    public ResponseEntity<Ticket> getTicket(@PathVariable Long id) {
        return ticketService.getTicket(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // GET /tickets — list all tickets with optional filters
    @GetMapping
    public ResponseEntity<List<Ticket>> getAllTickets(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority) {
        return ResponseEntity.ok(ticketService.getAllTickets(status, priority));
    }

    // DELETE /tickets/{id} — close ticket
    @DeleteMapping("/{id}")
    public ResponseEntity<String> closeTicket(@PathVariable Long id) {
        try {
            ticketService.closeTicket(id);
            return ResponseEntity.ok("Ticket closed successfully");
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // Helper: parse XML string to TicketRequest using JAXB
    private TicketRequest parseXml(String xml) {
        try {
            JAXBContext context = JAXBContext.newInstance(TicketRequest.class);
            Unmarshaller unmarshaller = context.createUnmarshaller();
            return (TicketRequest) unmarshaller.unmarshal(new StringReader(xml));
        } catch (Exception e) {
            log.error("XML parse error: {}", e.getMessage());
            return null;
        }
    }
}