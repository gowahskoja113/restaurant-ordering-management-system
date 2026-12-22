package com.roms.backend.category.service;

import com.roms.backend.category.dto.CategoryRequest;
import com.roms.backend.category.dto.CategoryResponse;
import com.roms.backend.category.entity.Category;
import com.roms.backend.category.entity.CategoryStatus;
import com.roms.backend.category.repository.CategoryRepository;
import com.roms.backend.common.exception.BusinessException;
import com.roms.backend.common.exception.ResourceNotFoundException;
import com.roms.backend.food.repository.FoodRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final FoodRepository foodRepository;

    public List<CategoryResponse> getActive() {
        return categoryRepository.findByStatusOrderById(CategoryStatus.ACTIVE).stream()
                .map(CategoryResponse::from).toList();
    }

    public List<CategoryResponse> getAll() {
        return categoryRepository.findAll(Sort.by("id")).stream().map(CategoryResponse::from).toList();
    }

    public Category getEntity(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục"));
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        return save(new Category(), request);
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        return save(getEntity(id), request);
    }

    /** Món đã xóa mềm vẫn tham chiếu tới danh mục, nên chỉ xóa được danh mục chưa từng có món. */
    @Transactional
    public void delete(Long id) {
        Category category = getEntity(id);
        if (foodRepository.existsByCategoryId(id)) {
            throw BusinessException.conflict("Danh mục đã có món, hãy chuyển sang trạng thái ngừng hoạt động");
        }
        categoryRepository.delete(category);
    }

    private CategoryResponse save(Category category, CategoryRequest request) {
        String name = request.name().trim();
        categoryRepository.findByName(name)
                .filter(existing -> !existing.getId().equals(category.getId()))
                .ifPresent(existing -> {
                    throw BusinessException.conflict("Tên danh mục đã tồn tại");
                });
        category.setName(name);
        category.setDescription(request.description());
        category.setStatus(request.status());
        return CategoryResponse.from(categoryRepository.save(category));
    }
}
