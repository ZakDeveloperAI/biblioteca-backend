package com.biblioteca.service;

import com.biblioteca.dto.LoanResponse;
import com.biblioteca.dto.PageResponse;
import com.biblioteca.entity.Fine;
import com.biblioteca.entity.Item;
import com.biblioteca.entity.Loan;
import com.biblioteca.entity.LoanStatus;
import com.biblioteca.entity.Reservation;
import com.biblioteca.entity.ReservationStatus;
import com.biblioteca.entity.User;
import com.biblioteca.exception.BadRequestException;
import com.biblioteca.exception.ConflictException;
import com.biblioteca.exception.NotFoundException;
import com.biblioteca.repository.FineRepository;
import com.biblioteca.repository.ItemRepository;
import com.biblioteca.repository.LoanRepository;
import com.biblioteca.repository.ReservationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class LoanService {

    private static final int LOAN_DAYS = 14;               // durata di un prestito
    private static final int MAX_ACTIVE_LOANS = 3;         // prestiti attivi contemporanei per utente
    private static final BigDecimal FINE_PER_DAY = new BigDecimal("0.50"); // euro per giorno di ritardo

    private final LoanRepository loanRepository;
    private final ItemRepository itemRepository;
    private final FineRepository fineRepository;
    private final ReservationRepository reservationRepository;
    private final UserService userService;

    public LoanService(LoanRepository loanRepository, ItemRepository itemRepository, FineRepository fineRepository,
                       ReservationRepository reservationRepository, UserService userService) {
        this.loanRepository = loanRepository;
        this.itemRepository = itemRepository;
        this.fineRepository = fineRepository;
        this.reservationRepository = reservationRepository;
        this.userService = userService;
    }

    // L'utente loggato prende in prestito un oggetto
    public LoanResponse borrow(String email, Long itemId) {
        User user = userService.getByEmail(email);
        // findByIdForUpdate blocca la riga: due richieste contemporanee non possono prendere l'ultima copia insieme
        Item item = itemRepository.findByIdForUpdate(itemId)
                .orElseThrow(() -> new NotFoundException("Item " + itemId + " not found"));

        if (item.getAvailableCopies() <= 0) {
            throw new ConflictException("No copies available right now: you can reserve it");
        }
        if (loanRepository.existsByUserAndItemAndStatus(user, item, LoanStatus.ACTIVE)) {
            throw new ConflictException("You already have this item on loan");
        }
        if (loanRepository.countByUserAndStatus(user, LoanStatus.ACTIVE) >= MAX_ACTIVE_LOANS) {
            throw new BadRequestException("You cannot have more than " + MAX_ACTIVE_LOANS + " active loans");
        }
        if (loanRepository.countOverdueByUser(user, LocalDate.now()) > 0) {
            throw new BadRequestException("You have overdue loans: return them first");
        }
        if (fineRepository.existsByUserAndPaidFalse(user)) {
            throw new BadRequestException("You have unpaid fines: pay them first");
        }

        Loan loan = new Loan();
        loan.setUser(user);
        loan.setItem(item);
        loan.setLoanDate(LocalDate.now());
        loan.setDueDate(LocalDate.now().plusDays(LOAN_DAYS));
        loan.setStatus(LoanStatus.ACTIVE);
        loanRepository.save(loan);

        item.setAvailableCopies(item.getAvailableCopies() - 1);
        itemRepository.save(item);

        // se l'utente aveva prenotato questo oggetto, la prenotazione e' soddisfatta
        List<Reservation> reservations =
                reservationRepository.findByUserAndItemAndStatus(user, item, ReservationStatus.PENDING);
        for (Reservation r : reservations) {
            r.setStatus(ReservationStatus.FULFILLED);
            reservationRepository.save(r);
        }

        return toResponse(loan);
    }

    // Il bibliotecario registra la restituzione. Se e' in ritardo crea una multa.
    public LoanResponse returnLoan(Long loanId) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new NotFoundException("Loan " + loanId + " not found"));
        if (loan.getStatus() == LoanStatus.RETURNED) {
            throw new ConflictException("This loan has already been returned");
        }

        LocalDate today = LocalDate.now();
        loan.setReturnDate(today);
        loan.setStatus(LoanStatus.RETURNED);
        loanRepository.save(loan);

        Item item = itemRepository.findByIdForUpdate(loan.getItem().getId())
                .orElseThrow(() -> new NotFoundException("Item not found"));
        item.setAvailableCopies(item.getAvailableCopies() + 1);
        itemRepository.save(item);

        if (today.isAfter(loan.getDueDate())) {
            long daysLate = ChronoUnit.DAYS.between(loan.getDueDate(), today);
            Fine fine = new Fine();
            fine.setLoan(loan);
            fine.setUser(loan.getUser());
            fine.setAmount(FINE_PER_DAY.multiply(BigDecimal.valueOf(daysLate)));
            fine.setPaid(false);
            fine.setCreatedAt(LocalDateTime.now());
            fineRepository.save(fine);
        }

        return toResponse(loan);
    }

    @Transactional(readOnly = true)
    public PageResponse<LoanResponse> myLoans(String email, LoanStatus status, int page, int size) {
        User user = userService.getByEmail(email);
        PageRequest pageable = PageRequest.of(page, size);
        Page<Loan> result;
        if (status == null) {
            result = loanRepository.findByUserOrderByLoanDateDesc(user, pageable);
        } else {
            result = loanRepository.findByUserAndStatusOrderByLoanDateDesc(user, status, pageable);
        }
        return toPage(result);
    }

    // Ricerca per il bibliotecario: stato + utente + intervallo di date, con ordinamento
    @Transactional(readOnly = true)
    public PageResponse<LoanResponse> search(LoanStatus status, Long userId, LocalDate from, LocalDate to,
                                             String direction, int page, int size) {
        LocalDate fromDate = (from == null) ? LocalDate.of(1900, 1, 1) : from;
        LocalDate toDate = (to == null) ? LocalDate.of(2999, 12, 31) : to;
        if (fromDate.isAfter(toDate)) {
            throw new BadRequestException("'from' date must be before 'to' date");
        }

        boolean allStatuses = (status == null);
        LoanStatus statusToUse = allStatuses ? LoanStatus.ACTIVE : status;
        long userFilter = (userId == null) ? 0 : userId;
        Sort sort = direction.equalsIgnoreCase("asc") ? Sort.by("loanDate").ascending() : Sort.by("loanDate").descending();

        Page<Loan> result = loanRepository.search(allStatuses, statusToUse, userFilter, fromDate, toDate,
                PageRequest.of(page, size, sort));
        return toPage(result);
    }

    @Transactional(readOnly = true)
    public PageResponse<LoanResponse> overdue(int page, int size) {
        return toPage(loanRepository.findOverdue(LocalDate.now(), PageRequest.of(page, size)));
    }

    private PageResponse<LoanResponse> toPage(Page<Loan> result) {
        List<LoanResponse> content = new ArrayList<>();
        for (Loan loan : result.getContent()) {
            content.add(toResponse(loan));
        }
        return PageResponse.of(content, result);
    }

    private LoanResponse toResponse(Loan l) {
        boolean overdue = l.getStatus() == LoanStatus.ACTIVE && l.getDueDate().isBefore(LocalDate.now());
        return new LoanResponse(l.getId(), l.getUser().getId(), l.getUser().getEmail(), l.getItem().getId(),
                l.getItem().getTitle(), l.getLoanDate(), l.getDueDate(), l.getReturnDate(), l.getStatus(), overdue);
    }
}
