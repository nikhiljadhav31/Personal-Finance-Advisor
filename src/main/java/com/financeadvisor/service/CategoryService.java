package com.financeadvisor.service;

import com.financeadvisor.dto.request.CategoryRequest;
import com.financeadvisor.dto.response.CategoryResponse;

import java.util.List;

public interface CategoryService {
    CategoryResponse createCategory(CategoryRequest request);
    CategoryResponse updateCategory(Long categoryId, CategoryRequest request);
    void deleteCategory(Long categoryId);
    List<CategoryResponse> getAllCategories();
}
