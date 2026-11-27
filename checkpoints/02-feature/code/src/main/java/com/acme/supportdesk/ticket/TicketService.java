package com.acme.supportdesk.ticket;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.acme.supportdesk.agent.Agent;
import com.acme.supportdesk.agent.AgentRepository;
import com.acme.supportdesk.common.BusinessRuleException;
import com.acme.supportdesk.common.NotFoundException;
import com.acme.supportdesk.sla.SlaPolicy;
import com.acme.supportdesk.ticket.dto.CreateTicketRequest;
import com.acme.supportdesk.ticket.dto.OverdueTicketResponse;
import com.acme.supportdesk.ticket.dto.TicketResponse;

/**
 * Business logic for tickets. Controllers stay thin and call into here;
 * this class returns DTOs so entities never leak out of the service layer.
 */
@Service
@Transactional
public class TicketService {

    private final TicketRepository tickets;
    private final AgentRepository agents;
    private final SlaPolicy slaPolicy;
    private final Clock clock;

    public TicketService(TicketRepository tickets, AgentRepository agents, SlaPolicy slaPolicy, Clock clock) {
        this.tickets = tickets;
        this.agents = agents;
        this.slaPolicy = slaPolicy;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> list(TicketStatus status) {
        List<Ticket> found = (status == null)
                ? tickets.findAll()
                : tickets.findByStatusOrderByCreatedAtAsc(status);
        return found.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TicketResponse get(Long id) {
        return toResponse(load(id));
    }

    /**
     * ACME-142: active tickets whose SLA deadline has passed, most overdue first.
     * Resolved/closed tickets are excluded by only loading TicketStatus.ACTIVE.
     */
    @Transactional(readOnly = true)
    public List<OverdueTicketResponse> findOverdue() {
        Instant now = clock.instant();
        return tickets.findByStatusInOrderByCreatedAtAsc(TicketStatus.ACTIVE).stream()
                .filter(ticket -> deadlineOf(ticket).isBefore(now))
                .sorted(Comparator.comparing(this::deadlineOf))   // earliest deadline = most overdue
                .map(ticket -> OverdueTicketResponse.from(
                        ticket,
                        deadlineOf(ticket),
                        Duration.between(deadlineOf(ticket), now).toHours()))
                .toList();
    }

    public TicketResponse create(CreateTicketRequest request) {
        Ticket ticket = new Ticket(
                request.title(),
                request.description(),
                request.customerEmail(),
                request.priority(),
                clock.instant());
        return toResponse(tickets.save(ticket));
    }

    public TicketResponse updateStatus(Long id, TicketStatus next) {
        Ticket ticket = load(id);
        ticket.moveTo(next, clock.instant());
        return toResponse(ticket);
    }

    public TicketResponse assign(Long id, Long agentId) {
        Ticket ticket = load(id);
        Agent agent = agents.findById(agentId).orElseThrow(() -> new NotFoundException("Agent", agentId));
        if (!agent.isActive()) {
            throw new BusinessRuleException("Agent " + agentId + " is inactive and cannot take tickets");
        }
        ticket.assignTo(agent);
        return toResponse(ticket);
    }

    private Ticket load(Long id) {
        return tickets.findById(id).orElseThrow(() -> new NotFoundException("Ticket", id));
    }

    private Instant deadlineOf(Ticket ticket) {
        return slaPolicy.deadlineFor(ticket.getPriority(), ticket.getCreatedAt());
    }

    private TicketResponse toResponse(Ticket ticket) {
        return TicketResponse.from(ticket, deadlineOf(ticket));
    }
}
