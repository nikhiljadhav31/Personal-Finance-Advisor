package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.CategoryRequest;
import com.financeadvisor.dto.response.CategoryResponse;
import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.BadRequestException;
import com.financeadvisor.repository.CategoryRepository;
import com.financeadvisor.service.CategoryService;
import com.financeadvisor.util.CurrentUserProvider;
import com.financeadvisor.util.EntityLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class CategoryServiceImpl implements CategoryService {

    private static final String NOT_FOUND_MESSAGE = "Category not found";

    private final CategoryRepository categoryRepository;
    private final CurrentUserProvider currentUserProvider;

    public CategoryServiceImpl(CategoryRepository categoryRepository, CurrentUserProvider currentUserProvider) {
        this.categoryRepository = categoryRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public CategoryResponse createCategory(CategoryRequest request) {
        User user = currentUserProvider.getCurrentUser();
        if (categoryRepository.existsByUserAndName(user, request.getName())) {
            throw new BadRequestException("Category name already exists");
        }
        Category category = categoryRepository.save(Category.builder()
                .user(user)
                .name(request.getName())
                .icon(request.getIcon())
                .colorCode(request.getColorCode())
                .build());
        return map(category);
    }

    @Override
    public CategoryResponse updateCategory(Long categoryId, CategoryRequest request) {
        User user = currentUserProvider.getCurrentUser();
        Category category = EntityLookup.require(categoryRepository.findByIdAndUser(categoryId, user), NOT_FOUND_MESSAGE);
        category.setName(request.getName());
        category.setIcon(request.getIcon());
        category.setColorCode(request.getColorCode());
        return map(categoryRepository.save(category));
    }

    @Override
    public void deleteCategory(Long categoryId) {
        User user = currentUserProvider.getCurrentUser();
        Category category = EntityLookup.require(categoryRepository.findByIdAndUser(categoryId, user), NOT_FOUND_MESSAGE);
        categoryRepository.delete(category);
    }

    @Override
    public List<CategoryResponse> getAllCategories() {
        User user = currentUserProvider.getCurrentUser();
        return categoryRepository.findByUser(user).stream()
                .map(this::map)
                .collect(Collectors.toList());
    }

    private CategoryResponse map(Category category) {
        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .icon(category.getIcon())
                .colorCode(category.getColorCode())
                .build();
    }
}
