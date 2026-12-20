package com.biblioteca.controller;

import com.biblioteca.dto.ItemIdRequest;
import com.biblioteca.dto.PageResponse;
import com.biblioteca.dto.ReservationResponse;
import com.biblioteca.service.ReservationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse create(Authentication authentication, @Valid @RequestBody ItemIdRequest request) {
        return reservationService.create(authentication.getName(), request.itemId());
    }

    @GetMapping("/my")
    public PageResponse<ReservationResponse> my(Authentication authentication,
                                                @RequestParam(defaultValue = "0") @Min(0) int page,
                                                @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return reservationService.myReservations(authentication.getName(), page, size);
    }

    // Annulla una propria prenotazione
    @DeleteMapping("/{id}")
    public ReservationResponse cancel(Authentication authentication, @PathVariable Long id) {
        return reservationService.cancel(authentication.getName(), id);
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public PageResponse<ReservationResponse> pending(@RequestParam(defaultValue = "0") @Min(0) int page,
                                                     @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return reservationService.pending(page, size);
    }
}
