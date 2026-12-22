package com.roms.backend.category.repository;

import com.roms.backend.category.entity.Category;
import com.roms.backend.category.entity.CategoryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByStatusOrderById(CategoryStatus status);

    Optional<Category> findByName(String name);
}
