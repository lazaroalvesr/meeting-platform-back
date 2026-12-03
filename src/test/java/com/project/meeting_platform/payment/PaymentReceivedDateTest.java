package com.project.meeting_platform.payment;

import com.project.meeting_platform.Model.*;
import com.project.meeting_platform.Enum.Payment.*;
import com.project.meeting_platform.Repository.Payment.PaymentRepository;
import com.project.meeting_platform.Repository.Project.ProjectRepository;
import com.project.meeting_platform.auth.Service.Payment.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentReceivedDateTest {
    private PaymentRepository repository;
    private PaymentService service;
    private Payment payment;
    private Project project;
    private final UUID id = UUID.randomUUID();
    private final ZoneId zone = ZoneId.of("America/Sao_Paulo");
    @BeforeEach void setup() {
        repository = mock(PaymentRepository.class);
        service = new PaymentService(repository, mock(ProjectRepository.class));
        project = mock(Project.class);
        User owner = new User("Ana", "ana@example.com", "hash");
        when(project.getOwner()).thenReturn(owner);
        when(project.getClient()).thenReturn(mock(Client.class));
        payment = new Payment(project, "Entrada", PaymentType.PROJECT, PaymentStatus.PENDING, new BigDecimal("382.50"), LocalDate.of(2026, 12, 14), null);
        when(repository.findById(id)).thenReturn(Optional.of(payment));
    }
    @Test void savesChosenDateWithoutChangingDueDateOrProject() {
        LocalDate chosen = LocalDate.now(zone).minusMonths(1).withDayOfMonth(15);
        var response = service.markAsPaid("ana@example.com", id, chosen);
        assertEquals(chosen, response.paidAt().atZone(zone).toLocalDate());
        assertEquals(PaymentStatus.PAID, response.status());
        assertEquals(LocalDate.of(2026, 12, 14), response.dueDate());
        verify(project, never()).update(any(), any(), any(), any(), any(), any(), any(), anyBoolean(), any(), any(), any(), any());
    }
    @Test void rejectsFutureDateBeforeMarkingPaid() {
        assertThrows(ResponseStatusException.class, () -> service.markAsPaid("ana@example.com", id, LocalDate.now(zone).plusDays(1)));
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        assertNull(payment.getPaidAt());
    }
    @Test void cannotChangeAnAlreadyPaidDate() {
        payment.markAsPaid();
        Instant originalDate = payment.getPaidAt();
        LocalDate chosen = LocalDate.now(zone).minusDays(7);
        assertEquals(originalDate, service.markAsPaid("ana@example.com", id, chosen).paidAt());
    }
    @Test void olderClientsWithoutDateStillUseToday() {
        assertEquals(LocalDate.now(zone), service.markAsPaid("ana@example.com", id).paidAt().atZone(zone).toLocalDate());
    }
    @Test void cannotChangeAnotherAccountsPayment() {
        assertThrows(ResponseStatusException.class, () -> service.markAsPaid("other@example.com", id, LocalDate.now(zone)));
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
    }
}
