package com.support.ticketsystem.service;

import com.support.ticketsystem.domain.Ticket;
import com.support.ticketsystem.domain.TicketStatus;
import com.support.ticketsystem.repository.TicketRepository;
import com.support.ticketsystem.service.exception.InvalidTicketStateException;
import com.support.ticketsystem.service.exception.TicketNotFoundException;
import com.support.ticketsystem.web.dto.TicketRequest;
import com.support.ticketsystem.web.dto.TicketUpdateRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TicketService {

    private final TicketRepository ticketRepository;

    public TicketService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    public Ticket create(TicketRequest request) {
        Ticket ticket = new Ticket(
                request.title(),
                request.description(),
                request.priority(),
                request.customerName(),
                request.customerEmail()
        );
        return ticketRepository.save(ticket);
    }

    @Transactional(readOnly = true)
    public Ticket getById(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Ticket> search(TicketStatus status, String keyword) {
        String trimmedKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        return ticketRepository.search(status, trimmedKeyword);
    }

    @Transactional(readOnly = true)
    public List<Ticket> findAll() {
        return ticketRepository.findAll();
    }

    public Ticket update(Long id, TicketUpdateRequest request) {
        Ticket ticket = getById(id);

        if (ticket.getStatus() == TicketStatus.CLOSED
                && request.status() != null
                && request.status() != TicketStatus.CLOSED) {
            throw new InvalidTicketStateException(
                    "Ticket " + id + " is closed and cannot be reopened via update. Use a dedicated reopen action.");
        }

        ticket.setTitle(request.title());
        ticket.setDescription(request.description());
        if (request.priority() != null) {
            ticket.setPriority(request.priority());
        }
        if (request.status() != null) {
            ticket.setStatus(request.status());
        }
        return ticket;
    }

    public Ticket close(Long id) {
        Ticket ticket = getById(id);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new InvalidTicketStateException("Ticket " + id + " is already closed.");
        }
        ticket.close();
        return ticket;
    }
}
