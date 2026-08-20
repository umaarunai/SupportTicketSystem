package com.support.ticketsystem.repository;

import com.support.ticketsystem.domain.Ticket;
import com.support.ticketsystem.domain.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByStatus(TicketStatus status);

    List<Ticket> findByCustomerEmailIgnoreCase(String customerEmail);

    @Query("""
        SELECT t FROM Ticket t
        WHERE (:status IS NULL OR t.status = :status)
          AND (:keyword IS NULL OR
               LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%')))
        ORDER BY t.createdAt DESC
        """)
    List<Ticket> search(@Param("status") TicketStatus status, @Param("keyword") String keyword);
}
