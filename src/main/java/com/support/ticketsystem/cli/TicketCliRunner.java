package com.support.ticketsystem.cli;

import com.support.ticketsystem.domain.Ticket;
import com.support.ticketsystem.domain.TicketPriority;
import com.support.ticketsystem.domain.TicketStatus;
import com.support.ticketsystem.service.TicketService;
import com.support.ticketsystem.service.exception.InvalidTicketStateException;
import com.support.ticketsystem.service.exception.TicketNotFoundException;
import com.support.ticketsystem.web.dto.TicketRequest;
import com.support.ticketsystem.web.dto.TicketUpdateRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

@Component
@Profile("cli")
public class TicketCliRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(TicketCliRunner.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final TicketService ticketService;
    private final Validator validator;

    public TicketCliRunner(TicketService ticketService, Validator validator) {
        this.ticketService = ticketService;
        this.validator = validator;
    }

    @Override
    public void run(String... args) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("=== Customer Support Ticket System (CLI) ===");
        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> createTicket(scanner);
                    case "2" -> searchTickets(scanner);
                    case "3" -> updateTicket(scanner);
                    case "4" -> closeTicket(scanner);
                    case "5" -> listAll();
                    case "0" -> running = false;
                    default -> System.out.println("Unrecognized option: " + choice);
                }
            } catch (TicketNotFoundException | InvalidTicketStateException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (DataAccessException e) {
                log.error("Database error in CLI", e);
                System.out.println("Error: could not reach the database. See logs for details.");
            } catch (Exception e) {
                log.error("Unexpected CLI error", e);
                System.out.println("Error: something went wrong (" + e.getMessage() + "). See logs for details.");
            }
        }
        System.out.println("Goodbye.");
    }

    private void printMenu() {
        System.out.println();
        System.out.println("1) Create ticket");
        System.out.println("2) Search tickets");
        System.out.println("3) Update ticket");
        System.out.println("4) Close ticket");
        System.out.println("5) List all tickets");
        System.out.println("0) Exit");
        System.out.print("> ");
    }

    private void createTicket(Scanner scanner) {
        System.out.print("Title: ");
        String title = scanner.nextLine().trim();
        System.out.print("Description: ");
        String description = scanner.nextLine().trim();
        System.out.print("Priority (LOW, MEDIUM, HIGH, URGENT): ");
        TicketPriority priority = parsePriority(scanner.nextLine().trim());
        System.out.print("Customer name: ");
        String customerName = scanner.nextLine().trim();
        System.out.print("Customer email: ");
        String customerEmail = scanner.nextLine().trim();

        TicketRequest request = new TicketRequest(title, description, priority, customerName, customerEmail);
        Set<ConstraintViolation<TicketRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            System.out.println("Validation error(s):");
            violations.forEach(v -> System.out.println(" - " + v.getPropertyPath() + ": " + v.getMessage()));
            return;
        }

        Ticket created = ticketService.create(request);
        System.out.println("Created ticket #" + created.getId());
    }

    private void searchTickets(Scanner scanner) {
        System.out.print("Status filter (OPEN, IN_PROGRESS, CLOSED, or blank for any): ");
        String statusInput = scanner.nextLine().trim();
        TicketStatus status = statusInput.isBlank() ? null : parseStatus(statusInput);

        System.out.print("Keyword (title/description, or blank): ");
        String keyword = scanner.nextLine().trim();

        List<Ticket> results = ticketService.search(status, keyword);
        printTickets(results);
    }

    private void updateTicket(Scanner scanner) {
        Long id = readId(scanner, "Ticket id to update: ");
        Ticket existing = ticketService.getById(id);

        System.out.print("New title [" + existing.getTitle() + "]: ");
        String title = orDefault(scanner.nextLine().trim(), existing.getTitle());

        System.out.print("New description [" + safe(existing.getDescription()) + "]: ");
        String description = orDefault(scanner.nextLine().trim(), existing.getDescription());

        System.out.print("New priority (LOW, MEDIUM, HIGH, URGENT) [" + existing.getPriority() + "]: ");
        String priorityInput = scanner.nextLine().trim();
        TicketPriority priority = priorityInput.isBlank() ? null : parsePriority(priorityInput);

        System.out.print("New status (OPEN, IN_PROGRESS, CLOSED) [" + existing.getStatus() + "]: ");
        String statusInput = scanner.nextLine().trim();
        TicketStatus status = statusInput.isBlank() ? null : parseStatus(statusInput);

        TicketUpdateRequest request = new TicketUpdateRequest(title, description, priority, status);
        Ticket updated = ticketService.update(id, request);
        System.out.println("Updated ticket #" + updated.getId());
    }

    private void closeTicket(Scanner scanner) {
        Long id = readId(scanner, "Ticket id to close: ");
        Ticket closed = ticketService.close(id);
        System.out.println("Closed ticket #" + closed.getId());
    }

    private void listAll() {
        printTickets(ticketService.findAll());
    }

    private void printTickets(List<Ticket> tickets) {
        if (tickets.isEmpty()) {
            System.out.println("No tickets found.");
            return;
        }
        for (Ticket t : tickets) {
            System.out.printf("#%d [%s/%s] %s - %s (%s) created %s%n",
                    t.getId(), t.getStatus(), t.getPriority(), t.getTitle(),
                    t.getCustomerName(), t.getCustomerEmail(), t.getCreatedAt().format(FMT));
        }
    }

    private Long readId(Scanner scanner, String prompt) {
        System.out.print(prompt);
        String input = scanner.nextLine().trim();
        try {
            return Long.parseLong(input);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + input + "' is not a valid ticket id");
        }
    }

    private TicketPriority parsePriority(String input) {
        try {
            return TicketPriority.valueOf(input.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("'" + input + "' is not a valid priority. Use LOW, MEDIUM, HIGH, or URGENT.");
        }
    }

    private TicketStatus parseStatus(String input) {
        try {
            return TicketStatus.valueOf(input.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("'" + input + "' is not a valid status. Use OPEN, IN_PROGRESS, or CLOSED.");
        }
    }

    private String orDefault(String input, String fallback) {
        return input.isBlank() ? fallback : input;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
