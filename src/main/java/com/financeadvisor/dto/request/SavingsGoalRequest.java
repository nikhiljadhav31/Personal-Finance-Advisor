package com.financeadvisor.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SavingsGoalRequest {
    
    @NotBlank(message = "Goal name is required")
    private String goalName;
    
    @NotNull(message = "Target amount is required")
    @DecimalMin(value = "0.01", message = "Target must be greater than 0")
    private BigDecimal targetAmount;
    
    @NotNull(message = "Deadline is required")
    private LocalDate deadline;
}
