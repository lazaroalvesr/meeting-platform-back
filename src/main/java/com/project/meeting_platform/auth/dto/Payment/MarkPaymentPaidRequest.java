package com.project.meeting_platform.auth.dto.Payment;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record MarkPaymentPaidRequest(@NotNull LocalDate receivedDate) {}
