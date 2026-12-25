package com.nik.reduction.repository;

import com.nik.reduction.model.Recipe;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RecipeRepository extends JpaRepository<Recipe, Long> {

    @Query("select recipe from Recipe recipe where recipe.owner.id = :ownerId")
    @EntityGraph(attributePaths = "ingredients")
    List<Recipe> findAllByOwnerId(@Param("ownerId") Long ownerId);

    @EntityGraph(attributePaths = "ingredients")
    Optional<Recipe> findByIdAndOwnerId(Long id, Long ownerId);

    @Query("select recipe.id from Recipe recipe where recipe.owner.id = :ownerId")
    Page<Long> findPageIds(@Param("ownerId") Long ownerId, Pageable pageable);

    @EntityGraph(attributePaths = "ingredients")
    List<Recipe> findByIdInAndOwnerId(Collection<Long> ids, Long ownerId);

    boolean existsByIdAndOwnerId(Long id, Long ownerId);

    @Modifying
    @Query("UPDATE Recipe r SET r.owner = (SELECT u FROM UserAccount u WHERE u.id = :ownerId) WHERE r.owner IS NULL")
    int claimUnownedRecipes(@Param("ownerId") Long ownerId);
}
