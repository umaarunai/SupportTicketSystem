package com.support.ticketsystem.web.dto;

import com.support.ticketsystem.domain.TicketPriority;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record TicketRequest(
        @NotBlank(message = "title must not be blank") String title,
        String description,
        @NotNull(message = "priority is required") TicketPriority priority,
        @NotBlank(message = "customerName must not be blank") String customerName,
        @NotBlank(message = "customerEmail must not be blank")
        @Email(message = "customerEmail must be a valid email address") String customerEmail
) {
}
