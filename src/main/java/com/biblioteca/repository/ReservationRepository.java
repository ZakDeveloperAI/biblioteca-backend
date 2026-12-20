package com.biblioteca.repository;

import com.biblioteca.entity.Item;
import com.biblioteca.entity.Reservation;
import com.biblioteca.entity.ReservationStatus;
import com.biblioteca.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    Page<Reservation> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    Page<Reservation> findByStatusOrderByCreatedAtAsc(ReservationStatus status, Pageable pageable);

    boolean existsByUserAndItemAndStatus(User user, Item item, ReservationStatus status);

    List<Reservation> findByUserAndItemAndStatus(User user, Item item, ReservationStatus status);
}
