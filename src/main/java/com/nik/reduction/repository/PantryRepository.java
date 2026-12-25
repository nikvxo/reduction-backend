package com.nik.reduction.repository;

import com.nik.reduction.model.PantryItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface PantryRepository extends JpaRepository<PantryItem, Long> {

    List<PantryItem> findByOwnerIdAndExpirationDateBefore(Long ownerId, LocalDate date);

    List<PantryItem> findByOwnerIdAndExpirationDateBetween(Long ownerId, LocalDate start, LocalDate end);

    @Query("SELECT p FROM PantryItem p WHERE p.owner.id = :ownerId ORDER BY p.expirationDate ASC NULLS LAST")
    List<PantryItem> findAllOrderByExpiration(@Param("ownerId") Long ownerId);

    Page<PantryItem> findAllByOwnerId(Long ownerId, Pageable pageable);

    java.util.Optional<PantryItem> findByIdAndOwnerId(Long id, Long ownerId);

    boolean existsByIdAndOwnerId(Long id, Long ownerId);

    @Modifying
    @Query("UPDATE PantryItem p SET p.owner = (SELECT u FROM UserAccount u WHERE u.id = :ownerId) WHERE p.owner IS NULL")
    int claimUnownedItems(@Param("ownerId") Long ownerId);
}
