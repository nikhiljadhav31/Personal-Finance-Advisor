package com.financeadvisor.serviceImpl;

import com.financeadvisor.TestAuthentication;
import com.financeadvisor.dto.request.CategoryRequest;
import com.financeadvisor.dto.response.CategoryResponse;
import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.BadRequestException;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.repository.CategoryRepository;
import com.financeadvisor.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    private CategoryServiceImpl service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new CategoryServiceImpl(categoryRepository, userRepository);
        user = TestAuthentication.user();
        TestAuthentication.authenticate(user.getEmail());
    }

    @AfterEach
    void tearDown() {
        TestAuthentication.clear();
    }

    private void currentUserExists() {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
    }

    private CategoryRequest request() {
        CategoryRequest request = new CategoryRequest();
        request.setName("Groceries");
        request.setIcon("cart");
        request.setColorCode("#FF0000");
        return request;
    }

    @Test
    void createCategoryPersistsCategoryForCurrentUser() {
        currentUserExists();
        when(categoryRepository.existsByUserAndName(user, "Groceries")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        CategoryResponse response = service.createCategory(request());

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());
        assertThat(captor.getValue().getUser()).isSameAs(user);
        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getName()).isEqualTo("Groceries");
        assertThat(response.getIcon()).isEqualTo("cart");
        assertThat(response.getColorCode()).isEqualTo("#FF0000");
    }

    @Test
    void createCategoryRejectsDuplicateName() {
        currentUserExists();
        when(categoryRepository.existsByUserAndName(user, "Groceries")).thenReturn(true);

        assertThatThrownBy(() -> service.createCategory(request()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Category name already exists");
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void createCategoryFailsWhenAuthenticatedUserIsUnknown() {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createCategory(request()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Authenticated user not found");
    }

    @Test
    void updateCategoryOverwritesEditableFields() {
        currentUserExists();
        Category existing = Category.builder().id(5L).user(user).name("Old").icon("old").colorCode("#000000").build();
        when(categoryRepository.findByIdAndUser(5L, user)).thenReturn(Optional.of(existing));
        when(categoryRepository.save(existing)).thenReturn(existing);

        CategoryResponse response = service.updateCategory(5L, request());

        assertThat(existing.getName()).isEqualTo("Groceries");
        assertThat(existing.getIcon()).isEqualTo("cart");
        assertThat(existing.getColorCode()).isEqualTo("#FF0000");
        assertThat(response.getId()).isEqualTo(5L);
    }

    @Test
    void updateCategoryFailsWhenCategoryBelongsToAnotherUser() {
        currentUserExists();
        when(categoryRepository.findByIdAndUser(5L, user)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateCategory(5L, request()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Category not found");
    }

    @Test
    void deleteCategoryRemovesOwnedCategory() {
        currentUserExists();
        Category existing = Category.builder().id(7L).user(user).name("Rent").build();
        when(categoryRepository.findByIdAndUser(7L, user)).thenReturn(Optional.of(existing));

        service.deleteCategory(7L);

        verify(categoryRepository).delete(existing);
    }

    @Test
    void deleteCategoryFailsWhenMissing() {
        currentUserExists();
        when(categoryRepository.findByIdAndUser(7L, user)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteCategory(7L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void getAllCategoriesMapsEveryCategory() {
        currentUserExists();
        when(categoryRepository.findByUser(user)).thenReturn(List.of(
                Category.builder().id(1L).user(user).name("Rent").build(),
                Category.builder().id(2L).user(user).name("Food").build()));

        List<CategoryResponse> responses = service.getAllCategories();

        assertThat(responses).extracting(CategoryResponse::getName).containsExactly("Rent", "Food");
    }
}
