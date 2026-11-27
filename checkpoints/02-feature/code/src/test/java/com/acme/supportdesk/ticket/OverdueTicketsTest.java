package com.acme.supportdesk.ticket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.acme.supportdesk.support.MutableClock;
import com.acme.supportdesk.support.TestClockConfig;
import com.acme.supportdesk.ticket.dto.CreateTicketRequest;
import com.acme.supportdesk.ticket.dto.OverdueTicketResponse;
import com.acme.supportdesk.ticket.dto.TicketResponse;

/** ACME-142 acceptance criteria, one test each. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestClockConfig.class)
@Transactional
class OverdueTicketsTest {

    @Autowired TicketService ticketService;
    @Autowired MockMvc mvc;
    @Autowired MutableClock clock;

    /** The clock bean is shared by every test in the run, so put it back to START each time. */
    @BeforeEach
    void resetClock() {
        clock.setInstant(TestClockConfig.START);
    }

    @Test
    void ac1_activeTicketPastItsDeadlineIsOverdue() {
        TicketResponse open = create(Priority.P1);                     // deadline = start + 4h
        TicketResponse inProgress = create(Priority.P1);
        ticketService.updateStatus(inProgress.id(), TicketStatus.IN_PROGRESS);
        TicketResponse notYet = create(Priority.P2);                   // deadline = start + 24h

        clock.advance(Duration.ofHours(5));

        assertThat(ids(ticketService.findOverdue()))
                .containsExactlyInAnyOrder(open.id(), inProgress.id())
                .doesNotContain(notYet.id());
    }

    @Test
    void ac2_resolvedAndClosedTicketsAreNeverOverdue() {
        TicketResponse resolved = create(Priority.P1);
        TicketResponse closed = create(Priority.P1);
        ticketService.updateStatus(resolved.id(), TicketStatus.RESOLVED);
        ticketService.updateStatus(closed.id(), TicketStatus.CLOSED);

        clock.advance(Duration.ofDays(30));

        assertThat(ticketService.findOverdue()).isEmpty();
    }

    @Test
    void ac3_deadlinesComeFromSlaPolicy() {
        create(Priority.P3);                                           // P3 target is 72h

        clock.advance(Duration.ofHours(71));
        assertThat(ticketService.findOverdue()).isEmpty();

        clock.advance(Duration.ofHours(2));                            // now 73h after creation
        List<OverdueTicketResponse> overdue = ticketService.findOverdue();
        assertThat(overdue).hasSize(1);
        assertThat(overdue.get(0).slaDeadline()).isEqualTo(TestClockConfig.START.plus(Duration.ofHours(72)));
        assertThat(overdue.get(0).hoursOverdue()).isEqualTo(1);
    }

    @Test
    void ac4_mostOverdueFirst() {
        TicketResponse p2 = create(Priority.P2);                       // deadline start + 24h
        TicketResponse p1 = create(Priority.P1);                       // deadline start + 4h

        clock.advance(Duration.ofHours(30));                           // p1: 26h over, p2: 6h over

        List<OverdueTicketResponse> overdue = ticketService.findOverdue();
        assertThat(ids(overdue)).containsExactly(p1.id(), p2.id());
        assertThat(overdue).extracting(OverdueTicketResponse::hoursOverdue).containsExactly(26L, 6L);
    }

    @Test
    void ac5_noOverdueTicketsReturnsEmptyList() throws Exception {
        create(Priority.P3);

        mvc.perform(get("/api/tickets/overdue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void endpointReturnsTheFieldsTheSupportLeadAskedFor() throws Exception {
        create(Priority.P1);
        clock.advance(Duration.ofHours(7));

        mvc.perform(get("/api/tickets/overdue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].priority").value("P1"))
                .andExpect(jsonPath("$[0].status").value("OPEN"))
                .andExpect(jsonPath("$[0].slaDeadline").value("2026-11-02T13:00:00Z"))
                .andExpect(jsonPath("$[0].hoursOverdue").value(3));
    }

    private TicketResponse create(Priority priority) {
        return ticketService.create(new CreateTicketRequest(
                "Something is broken", "Details.", "user@customer.example", priority));
    }

    private static List<Long> ids(List<OverdueTicketResponse> overdue) {
        return overdue.stream().map(OverdueTicketResponse::id).toList();
    }
}
