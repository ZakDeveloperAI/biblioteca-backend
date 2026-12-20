package com.biblioteca.dto;

import com.biblioteca.entity.LoanStatus;

import java.time.LocalDate;

public record LoanResponse(
        Long id,
        Long userId,
        String userEmail,
        Long itemId,
        String itemTitle,
        LocalDate loanDate,
        LocalDate dueDate,
        LocalDate returnDate,
        LoanStatus status,
        boolean overdue
) {
}
