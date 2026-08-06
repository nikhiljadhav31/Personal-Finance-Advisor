package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.CategoryRequest;
import com.financeadvisor.dto.response.CategoryResponse;
import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.BadRequestException;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.repository.BudgetRepository;
import com.financeadvisor.repository.CategoryRepository;
import com.financeadvisor.repository.ExpenseRepository;
import com.financeadvisor.service.CategoryService;
import com.financeadvisor.util.CurrentUserProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ExpenseRepository expenseRepository;
    private final BudgetRepository budgetRepository;
    private final CurrentUserProvider currentUserProvider;

    public CategoryServiceImpl(CategoryRepository categoryRepository,
                               ExpenseRepository expenseRepository,
                               BudgetRepository budgetRepository,
                               CurrentUserProvider currentUserProvider) {
        this.categoryRepository = categoryRepository;
        this.expenseRepository = expenseRepository;
        this.budgetRepository = budgetRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public CategoryResponse createCategory(CategoryRequest request) {
        User user = currentUserProvider.require();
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
        User user = currentUserProvider.require();
        Category category = requireCategory(categoryId, user);
        if (!category.getName().equals(request.getName())
                && categoryRepository.existsByUserAndName(user, request.getName())) {
            throw new BadRequestException("Category name already exists");
        }
        category.setName(request.getName());
        category.setIcon(request.getIcon());
        category.setColorCode(request.getColorCode());
        return map(categoryRepository.save(category));
    }

    @Override
    public void deleteCategory(Long categoryId) {
        User user = currentUserProvider.require();
        Category category = requireCategory(categoryId, user);
        if (expenseRepository.existsByCategory(category)) {
            throw new BadRequestException("Category still has expenses. Reassign or delete them first.");
        }
        if (budgetRepository.existsByCategory(category)) {
            throw new BadRequestException("Category still has budgets. Delete them first.");
        }
        categoryRepository.delete(category);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {
        User user = currentUserProvider.require();
        return categoryRepository.findByUser(user).stream()
                .map(this::map)
                .toList();
    }

    private Category requireCategory(Long categoryId, User user) {
        return categoryRepository.findByIdAndUser(categoryId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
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
