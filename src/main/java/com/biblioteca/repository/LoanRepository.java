package com.biblioteca.repository;

import com.biblioteca.dto.TopItemResponse;
import com.biblioteca.entity.Item;
import com.biblioteca.entity.Loan;
import com.biblioteca.entity.LoanStatus;
import com.biblioteca.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    // --- query methods ---
    Page<Loan> findByUserOrderByLoanDateDesc(User user, Pageable pageable);

    Page<Loan> findByUserAndStatusOrderByLoanDateDesc(User user, LoanStatus status, Pageable pageable);

    long countByUserAndStatus(User user, LoanStatus status);

    boolean existsByUserAndItemAndStatus(User user, Item item, LoanStatus status);

    boolean existsByUserAndItem(User user, Item item);

    // --- JPQL ---
    // Prestiti scaduti (ancora attivi con data di scadenza passata)
    @Query("SELECT l FROM Loan l WHERE l.status = com.biblioteca.entity.LoanStatus.ACTIVE AND l.dueDate < :today "
            + "ORDER BY l.dueDate ASC")
    Page<Loan> findOverdue(@Param("today") LocalDate today, Pageable pageable);

    @Query("SELECT COUNT(l) FROM Loan l WHERE l.user = :user AND l.status = com.biblioteca.entity.LoanStatus.ACTIVE AND l.dueDate < :today")
    long countOverdueByUser(@Param("user") User user, @Param("today") LocalDate today);

    // Filtri combinati per il bibliotecario: stato + utente + intervallo di date del prestito
    // Convenzione: allStatuses = true -> ignora lo stato; userId = 0 -> ignora l'utente
    @Query("SELECT l FROM Loan l WHERE (:allStatuses = true OR l.status = :status) "
            + "AND (:userId = 0 OR l.user.id = :userId) "
            + "AND l.loanDate >= :fromDate AND l.loanDate <= :toDate")
    Page<Loan> search(@Param("allStatuses") boolean allStatuses,
                      @Param("status") LoanStatus status,
                      @Param("userId") long userId,
                      @Param("fromDate") LocalDate fromDate,
                      @Param("toDate") LocalDate toDate,
                      Pageable pageable);

    // Aggregazione: gli oggetti piu' prestati (GROUP BY + COUNT + ORDER BY)
    @Query("SELECT new com.biblioteca.dto.TopItemResponse(i.id, i.title, COUNT(l)) "
            + "FROM Loan l JOIN l.item i GROUP BY i.id, i.title ORDER BY COUNT(l) DESC")
    List<TopItemResponse> findTopBorrowed(Pageable pageable);
}
