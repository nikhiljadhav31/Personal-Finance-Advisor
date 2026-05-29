package com.financeadvisor.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BudgetResponse {
    
    private Long id;
    private String categoryName;
    private BigDecimal limitAmount;
    private BigDecimal actualSpent;
    private Double percentage;
    private Integer month;
    private Integer year;
}
