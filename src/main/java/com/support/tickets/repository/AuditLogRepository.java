package com.support.tickets.repository;

import com.support.tickets.model.TicketAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<TicketAuditLog, Long> {

    List<TicketAuditLog> findByTicketId(Long ticketId);
}