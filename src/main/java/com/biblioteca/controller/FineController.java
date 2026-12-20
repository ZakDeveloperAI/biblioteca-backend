package com.biblioteca.controller;

import com.biblioteca.dto.FineResponse;
import com.biblioteca.dto.PageResponse;
import com.biblioteca.service.FineService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fines")
public class FineController {

    private final FineService fineService;

    public FineController(FineService fineService) {
        this.fineService = fineService;
    }

    @GetMapping("/my")
    public PageResponse<FineResponse> my(Authentication authentication,
                                         @RequestParam(defaultValue = "0") @Min(0) int page,
                                         @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return fineService.myFines(authentication.getName(), page, size);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public PageResponse<FineResponse> all(@RequestParam(defaultValue = "0") @Min(0) int page,
                                         @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return fineService.all(page, size);
    }

    // Il bibliotecario registra il pagamento della multa
    @PostMapping("/{id}/pay")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public FineResponse pay(@PathVariable Long id) {
        return fineService.pay(id);
    }
}
