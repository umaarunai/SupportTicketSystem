package com.support.ticketsystem.web;

import com.support.ticketsystem.domain.Ticket;
import com.support.ticketsystem.domain.TicketStatus;
import com.support.ticketsystem.service.TicketService;
import com.support.ticketsystem.web.dto.TicketRequest;
import com.support.ticketsystem.web.dto.TicketResponse;
import com.support.ticketsystem.web.dto.TicketUpdateRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    public ResponseEntity<TicketResponse> create(@Valid @RequestBody TicketRequest request) {
        Ticket created = ticketService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(TicketResponse.from(created));
    }

    @GetMapping("/{id}")
    public TicketResponse getById(@PathVariable Long id) {
        return TicketResponse.from(ticketService.getById(id));
    }

    @GetMapping
    public List<TicketResponse> search(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) String keyword) {
        return ticketService.search(status, keyword).stream()
                .map(TicketResponse::from)
                .toList();
    }

    @PutMapping("/{id}")
    public TicketResponse update(@PathVariable Long id, @Valid @RequestBody TicketUpdateRequest request) {
        return TicketResponse.from(ticketService.update(id, request));
    }

    @PostMapping("/{id}/close")
    public TicketResponse close(@PathVariable Long id) {
        return TicketResponse.from(ticketService.close(id));
    }
}
