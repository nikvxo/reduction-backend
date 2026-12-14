package com.nik.reduction.repository;

import com.nik.reduction.model.Recipe;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RecipeRepository extends JpaRepository<Recipe, Long> {

    @Override
    @EntityGraph(attributePaths = "ingredients")
    List<Recipe> findAll();

    @Override
    @EntityGraph(attributePaths = "ingredients")
    Optional<Recipe> findById(Long id);

    @Query("select recipe.id from Recipe recipe")
    Page<Long> findPageIds(Pageable pageable);

    @EntityGraph(attributePaths = "ingredients")
    List<Recipe> findByIdIn(Collection<Long> ids);
}
