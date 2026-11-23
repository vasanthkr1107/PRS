package com.pugazhtex.service;

import com.pugazhtex.dto.CategoryDto.*;
import com.pugazhtex.exception.ResourceNotFoundException;
import com.pugazhtex.model.Category;
import com.pugazhtex.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findAllByOrderByDisplayOrderAsc()
                .stream()
                .map(CategoryResponse::new)
                .collect(Collectors.toList());
    }

    public CategoryResponse getCategoryById(String id) {
        Category c = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "ID", id));
        return new CategoryResponse(c);
    }

    @Transactional
    public CategoryResponse createCategory(CategoryUpsertRequest req) {
        if (categoryRepository.existsById(req.getId().trim().toLowerCase())) {
            throw new IllegalArgumentException("Category with ID '" + req.getId() + "' already exists");
        }

        Category category = new Category();
        category.setId(req.getId().trim().toLowerCase());
        category.setLabel(req.getLabel().trim());
        category.setDescription(req.getDescription());
        category.setBannerImage(req.getBannerImage());
        category.setDisplayOrder(req.getDisplayOrder() != null ? req.getDisplayOrder() : 0);

        Category saved = categoryRepository.save(category);
        return new CategoryResponse(saved);
    }

    @Transactional
    public CategoryResponse updateCategory(String id, CategoryUpsertRequest req) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "ID", id));

        category.setLabel(req.getLabel().trim());
        category.setDescription(req.getDescription());
        category.setBannerImage(req.getBannerImage());
        if (req.getDisplayOrder() != null) {
            category.setDisplayOrder(req.getDisplayOrder());
        }

        Category saved = categoryRepository.save(category);
        return new CategoryResponse(saved);
    }

    @Transactional
    public void deleteCategory(String id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "ID", id));
        categoryRepository.delete(category);
    }
}
