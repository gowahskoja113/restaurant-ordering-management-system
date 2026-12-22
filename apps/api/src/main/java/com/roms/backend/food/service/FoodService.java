package com.roms.backend.food.service;

import com.roms.backend.category.entity.CategoryStatus;
import com.roms.backend.category.service.CategoryService;
import com.roms.backend.common.exception.BusinessException;
import com.roms.backend.common.exception.ResourceNotFoundException;
import com.roms.backend.common.response.PageResponse;
import com.roms.backend.common.util.QueryUtils;
import com.roms.backend.food.dto.FoodRequest;
import com.roms.backend.food.dto.FoodResponse;
import com.roms.backend.food.entity.Food;
import com.roms.backend.food.entity.FoodStatus;
import com.roms.backend.food.repository.FoodRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FoodService {

    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final FoodRepository foodRepository;
    private final CategoryService categoryService;
    private final CloudinaryClient cloudinaryClient;

    /** @param publicOnly true thì ẩn món thuộc danh mục đã ngừng hoạt động (menu của khách) */
    public PageResponse<FoodResponse> search(Long categoryId, String keyword, boolean publicOnly, int page, int size) {
        Specification<Food> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("deleted")));
            if (publicOnly) {
                predicates.add(cb.equal(root.get("category").get("status"), CategoryStatus.ACTIVE));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (StringUtils.hasText(keyword)) {
                predicates.add(cb.like(cb.lower(root.get("name")), QueryUtils.contains(keyword),
                        QueryUtils.LIKE_ESCAPE));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PageResponse.from(foodRepository
                .findAll(spec, QueryUtils.page(page, size, Sort.by("category.id", "name", "id")))
                .map(FoodResponse::from));
    }

    public FoodResponse getById(Long id) {
        return FoodResponse.from(getEntity(id));
    }

    /** Dùng khi tạo order: chỉ trả về món thực sự đặt được. */
    public Food getAvailableFood(Long id) {
        Food food = getEntity(id);
        if (!food.isOrderable()) {
            throw BusinessException.conflict("Món \"" + food.getName() + "\" hiện đã hết");
        }
        return food;
    }

    @Transactional
    public FoodResponse create(FoodRequest request) {
        return save(new Food(), request);
    }

    @Transactional
    public FoodResponse update(Long id, FoodRequest request) {
        return save(getEntity(id), request);
    }

    @Transactional
    public FoodResponse changeStatus(Long id, FoodStatus status) {
        Food food = getEntity(id);
        food.setStatus(status);
        return FoodResponse.from(food);
    }

    @Transactional
    public void delete(Long id) {
        getEntity(id).setDeleted(true);
    }

    @Transactional
    public FoodResponse uploadImage(Long id, MultipartFile file) {
        if (file.isEmpty() || !IMAGE_TYPES.contains(file.getContentType())) {
            throw BusinessException.badRequest("Chỉ nhận ảnh JPG, PNG hoặc WebP");
        }
        Food food = getEntity(id);
        food.setImageUrl(cloudinaryClient.upload(file.getResource()));
        return FoodResponse.from(food);
    }

    private Food getEntity(Long id) {
        return foodRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy món"));
    }

    private FoodResponse save(Food food, FoodRequest request) {
        food.setName(request.name().trim());
        food.setDescription(request.description());
        food.setPrice(request.price());
        food.setImageUrl(StringUtils.hasText(request.imageUrl()) ? request.imageUrl() : null);
        food.setCategory(categoryService.getEntity(request.categoryId()));
        food.setStatus(request.status());
        return FoodResponse.from(foodRepository.save(food));
    }
}
