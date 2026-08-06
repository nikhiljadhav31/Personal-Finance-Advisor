package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.CategoryRequest;
import com.financeadvisor.dto.response.CategoryResponse;
import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.BadRequestException;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.exception.UnauthorizedException;
import com.financeadvisor.repository.CategoryRepository;
import com.financeadvisor.repository.UserRepository;
import com.financeadvisor.service.CategoryService;
import com.financeadvisor.util.SecurityUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public CategoryServiceImpl(CategoryRepository categoryRepository, UserRepository userRepository) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @Override
    public CategoryResponse createCategory(CategoryRequest request) {
        User user = getCurrentUser();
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
        User user = getCurrentUser();
        Category category = categoryRepository.findByIdAndUser(categoryId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        category.setName(request.getName());
        category.setIcon(request.getIcon());
        category.setColorCode(request.getColorCode());
        return map(categoryRepository.save(category));
    }

    @Override
    public void deleteCategory(Long categoryId) {
        User user = getCurrentUser();
        Category category = categoryRepository.findByIdAndUser(categoryId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        categoryRepository.delete(category);
    }

    @Override
    public List<CategoryResponse> getAllCategories() {
        User user = getCurrentUser();
        return categoryRepository.findByUser(user).stream()
                .map(this::map)
                .collect(Collectors.toList());
    }

    private User getCurrentUser() {
        String email = SecurityUtil.requireCurrentUserEmail();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Authenticated user no longer exists"));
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
