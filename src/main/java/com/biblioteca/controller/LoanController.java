package com.biblioteca.controller;

import com.biblioteca.dto.ItemIdRequest;
import com.biblioteca.dto.LoanResponse;
import com.biblioteca.dto.PageResponse;
import com.biblioteca.entity.LoanStatus;
import com.biblioteca.service.LoanService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    // Qualsiasi utente loggato prende in prestito per se stesso
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoanResponse borrow(Authentication authentication, @Valid @RequestBody ItemIdRequest request) {
        return loanService.borrow(authentication.getName(), request.itemId());
    }

    @GetMapping("/my")
    public PageResponse<LoanResponse> myLoans(Authentication authentication,
                                              @RequestParam(required = false) LoanStatus status,
                                              @RequestParam(defaultValue = "0") @Min(0) int page,
                                              @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return loanService.myLoans(authentication.getName(), status, page, size);
    }

    // ---------- Solo bibliotecari e admin

    @GetMapping
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public PageResponse<LoanResponse> search(@RequestParam(required = false) LoanStatus status,
                                             @RequestParam(required = false) Long userId,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                             @RequestParam(defaultValue = "desc") String direction,
                                             @RequestParam(defaultValue = "0") @Min(0) int page,
                                             @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return loanService.search(status, userId, from, to, direction, page, size);
    }

    @GetMapping("/overdue")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public PageResponse<LoanResponse> overdue(@RequestParam(defaultValue = "0") @Min(0) int page,
                                              @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return loanService.overdue(page, size);
    }

    @PostMapping("/{id}/return")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public LoanResponse returnLoan(@PathVariable Long id) {
        return loanService.returnLoan(id);
    }
}
