package com.biblioteca.repository;

import com.biblioteca.entity.Fine;
import com.biblioteca.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FineRepository extends JpaRepository<Fine, Long> {

    Page<Fine> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    boolean existsByUserAndPaidFalse(User user);
}
