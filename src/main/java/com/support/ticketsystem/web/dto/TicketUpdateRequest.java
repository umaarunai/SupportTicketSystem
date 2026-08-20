package com.support.ticketsystem.web.dto;

import com.support.ticketsystem.domain.TicketPriority;
import com.support.ticketsystem.domain.TicketStatus;
import jakarta.validation.constraints.NotBlank;

public record TicketUpdateRequest(
        @NotBlank(message = "title must not be blank") String title,
        String description,
        TicketPriority priority,
        TicketStatus status
) {
}
