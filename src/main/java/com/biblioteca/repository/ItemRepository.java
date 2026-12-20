package com.biblioteca.repository;

import com.biblioteca.entity.Item;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ItemRepository extends JpaRepository<Item, Long> {

    // Ricerca nel catalogo: tutti i filtri si combinano con AND.
    // Convenzione: "" = filtro non usato, categoryId = 0 = filtro non usato, onlyAvailable = false = filtro non usato
    @Query("SELECT i FROM Item i WHERE "
            + "(:title = '' OR LOWER(i.title) LIKE LOWER(CONCAT('%', :title, '%'))) "
            + "AND (:type = '' OR i.itemType = :type) "
            + "AND (:categoryId = 0 OR i.category.id = :categoryId) "
            + "AND (:onlyAvailable = false OR i.availableCopies > 0) "
            + "AND (:author = '' OR EXISTS (SELECT a.id FROM i.authors a WHERE LOWER(a.name) LIKE LOWER(CONCAT('%', :author, '%'))))")
    Page<Item> search(@Param("title") String title,
                      @Param("type") String type,
                      @Param("categoryId") long categoryId,
                      @Param("onlyAvailable") boolean onlyAvailable,
                      @Param("author") String author,
                      Pageable pageable);

    // Blocca la riga mentre si presta: evita che due utenti prendano l'ultima copia insieme
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Item i WHERE i.id = :id")
    Optional<Item> findByIdForUpdate(@Param("id") Long id);

    long countByCategoryId(Long categoryId);
}
