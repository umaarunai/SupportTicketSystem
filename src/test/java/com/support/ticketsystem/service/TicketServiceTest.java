package com.support.ticketsystem.service;

import com.support.ticketsystem.domain.Ticket;
import com.support.ticketsystem.domain.TicketPriority;
import com.support.ticketsystem.domain.TicketStatus;
import com.support.ticketsystem.repository.TicketRepository;
import com.support.ticketsystem.service.exception.InvalidTicketStateException;
import com.support.ticketsystem.service.exception.TicketNotFoundException;
import com.support.ticketsystem.web.dto.TicketRequest;
import com.support.ticketsystem.web.dto.TicketUpdateRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @InjectMocks
    private TicketService ticketService;

    @Test
    void createSavesANewOpenTicket() {
        TicketRequest request = new TicketRequest(
                "Printer jam", "Jams every print", TicketPriority.HIGH, "Jane Doe", "jane@example.com");
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket created = ticketService.create(request);

        assertThat(created.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(created.getTitle()).isEqualTo("Printer jam");
        assertThat(created.getCustomerEmail()).isEqualTo("jane@example.com");
    }

    @Test
    void getByIdThrowsWhenMissing() {
        when(ticketRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getById(42L))
                .isInstanceOf(TicketNotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void closeThrowsWhenAlreadyClosed() {
        Ticket ticket = new Ticket("Title", "Desc", TicketPriority.LOW, "Bob", "bob@example.com");
        ticket.close();
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> ticketService.close(1L))
                .isInstanceOf(InvalidTicketStateException.class)
                .hasMessageContaining("already closed");
    }

    @Test
    void updateRejectsReopeningAClosedTicket() {
        Ticket ticket = new Ticket("Title", "Desc", TicketPriority.LOW, "Bob", "bob@example.com");
        ticket.close();
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        TicketUpdateRequest request = new TicketUpdateRequest("Title", "Desc", null, TicketStatus.OPEN);

        assertThatThrownBy(() -> ticketService.update(1L, request))
                .isInstanceOf(InvalidTicketStateException.class)
                .hasMessageContaining("cannot be reopened");
    }
}
