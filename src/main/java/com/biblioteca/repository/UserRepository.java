package com.biblioteca.repository;

import com.biblioteca.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    // Query method: Spring crea la query leggendo il nome del metodo
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
