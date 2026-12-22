package com.roms.backend.food.repository;

import com.roms.backend.food.entity.Food;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface FoodRepository extends JpaRepository<Food, Long>, JpaSpecificationExecutor<Food> {

    Optional<Food> findByIdAndDeletedFalse(Long id);

    boolean existsByCategoryId(Long categoryId);
}
