package com.support.tickets.dto;

import jakarta.xml.bind.annotation.*;
import lombok.Data;

@Data
@XmlRootElement(name = "Ticket")
@XmlAccessorType(XmlAccessType.FIELD)
public class TicketRequest {

    private Long customerId;
    private String issueType;
    private String priority;
    private String description;
    private String submittedAt;

    // Customer tier for priority logic (optional, can come from a separate call)
    @XmlTransient
    private String customerTier; // PREMIUM, STANDARD, BASIC
}