package com.biblioteca.repository;

import com.biblioteca.entity.Item;
import com.biblioteca.entity.Review;
import com.biblioteca.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Page<Review> findByItemIdOrderByCreatedAtDesc(Long itemId, Pageable pageable);

    boolean existsByUserAndItem(User user, Item item);

    // Aggregazione: voto medio (null se non ci sono recensioni)
    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.item.id = :itemId")
    Double findAverageRating(@Param("itemId") Long itemId);
}
