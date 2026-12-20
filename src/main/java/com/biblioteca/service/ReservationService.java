package com.biblioteca.service;

import com.biblioteca.dto.PageResponse;
import com.biblioteca.dto.ReservationResponse;
import com.biblioteca.entity.Item;
import com.biblioteca.entity.LoanStatus;
import com.biblioteca.entity.Reservation;
import com.biblioteca.entity.ReservationStatus;
import com.biblioteca.entity.User;
import com.biblioteca.exception.ConflictException;
import com.biblioteca.exception.ForbiddenException;
import com.biblioteca.exception.NotFoundException;
import com.biblioteca.repository.ItemRepository;
import com.biblioteca.repository.LoanRepository;
import com.biblioteca.repository.ReservationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final ItemRepository itemRepository;
    private final LoanRepository loanRepository;
    private final UserService userService;

    public ReservationService(ReservationRepository reservationRepository, ItemRepository itemRepository,
                              LoanRepository loanRepository, UserService userService) {
        this.reservationRepository = reservationRepository;
        this.itemRepository = itemRepository;
        this.loanRepository = loanRepository;
        this.userService = userService;
    }

    // Si puo' prenotare solo un oggetto senza copie disponibili
    public ReservationResponse create(String email, Long itemId) {
        User user = userService.getByEmail(email);
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Item " + itemId + " not found"));

        if (item.getAvailableCopies() > 0) {
            throw new ConflictException("Copies are available: borrow the item directly");
        }
        if (loanRepository.existsByUserAndItemAndStatus(user, item, LoanStatus.ACTIVE)) {
            throw new ConflictException("You already have this item on loan");
        }
        if (reservationRepository.existsByUserAndItemAndStatus(user, item, ReservationStatus.PENDING)) {
            throw new ConflictException("You already reserved this item");
        }

        Reservation reservation = new Reservation();
        reservation.setUser(user);
        reservation.setItem(item);
        reservation.setStatus(ReservationStatus.PENDING);
        reservation.setCreatedAt(LocalDateTime.now());
        return toResponse(reservationRepository.save(reservation));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReservationResponse> myReservations(String email, int page, int size) {
        User user = userService.getByEmail(email);
        return toPage(reservationRepository.findByUserOrderByCreatedAtDesc(user, PageRequest.of(page, size)));
    }

    // Per il bibliotecario: prenotazioni in attesa, dalla piu' vecchia (ordine di arrivo)
    @Transactional(readOnly = true)
    public PageResponse<ReservationResponse> pending(int page, int size) {
        return toPage(reservationRepository.findByStatusOrderByCreatedAtAsc(ReservationStatus.PENDING,
                PageRequest.of(page, size)));
    }

    public ReservationResponse cancel(String email, Long id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation " + id + " not found"));
        if (!reservation.getUser().getEmail().equals(email)) {
            throw new ForbiddenException("You can cancel only your own reservations");
        }
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new ConflictException("Only pending reservations can be cancelled");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
        return toResponse(reservationRepository.save(reservation));
    }

    private PageResponse<ReservationResponse> toPage(Page<Reservation> result) {
        List<ReservationResponse> content = new ArrayList<>();
        for (Reservation r : result.getContent()) {
            content.add(toResponse(r));
        }
        return PageResponse.of(content, result);
    }

    private ReservationResponse toResponse(Reservation r) {
        return new ReservationResponse(r.getId(), r.getUser().getId(), r.getUser().getEmail(),
                r.getItem().getId(), r.getItem().getTitle(), r.getStatus(), r.getCreatedAt());
    }
}
