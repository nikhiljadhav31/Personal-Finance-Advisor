package com.financeadvisor.controller;

import com.financeadvisor.dto.request.CategoryRequest;
import com.financeadvisor.dto.response.CategoryResponse;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.service.CategoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static com.financeadvisor.controller.ControllerTestSupport.json;
import static com.financeadvisor.controller.ControllerTestSupport.mockMvc;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CategoryControllerTest {

    @Mock
    private CategoryService categoryService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = mockMvc(new CategoryController(categoryService));
    }

    private CategoryRequest request() {
        CategoryRequest request = new CategoryRequest();
        request.setName("Food");
        request.setIcon("cart");
        request.setColorCode("#FF0000");
        return request;
    }

    private CategoryResponse response() {
        return CategoryResponse.builder().id(1L).name("Food").icon("cart").colorCode("#FF0000").build();
    }

    @Test
    void createCategoryReturnsCreatedCategory() throws Exception {
        when(categoryService.createCategory(any(CategoryRequest.class))).thenReturn(response());

        mvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content(json(request())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Food"));
    }

    @Test
    void createCategoryRejectsBlankName() throws Exception {
        CategoryRequest request = request();
        request.setName("  ");

        mvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("name: Category name is required"));
        verify(categoryService, never()).createCategory(any());
    }

    @Test
    void listCategoriesReturnsAllCategories() throws Exception {
        when(categoryService.getAllCategories()).thenReturn(List.of(response()));

        mvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(1));
    }

    @Test
    void updateCategoryPassesPathIdToService() throws Exception {
        when(categoryService.updateCategory(eq(7L), any(CategoryRequest.class))).thenReturn(response());

        mvc.perform(put("/api/categories/7").contentType(MediaType.APPLICATION_JSON).content(json(request())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Food"));
        verify(categoryService).updateCategory(eq(7L), any(CategoryRequest.class));
    }

    @Test
    void deleteCategoryReturnsSuccessMessage() throws Exception {
        mvc.perform(delete("/api/categories/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        verify(categoryService).deleteCategory(7L);
    }

    @Test
    void missingCategoryIsReportedAsNotFound() throws Exception {
        doThrow(new ResourceNotFoundException("Category not found")).when(categoryService).deleteCategory(7L);

        mvc.perform(delete("/api/categories/7"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Category not found"));
    }
}
