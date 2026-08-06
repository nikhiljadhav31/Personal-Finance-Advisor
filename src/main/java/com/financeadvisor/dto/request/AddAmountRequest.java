package com.financeadvisor.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AddAmountRequest {

    /**
     * Positive to contribute, negative to correct/withdraw. Never zero.
     */
    @NotNull(message = "Amount is required")
    private BigDecimal amount;
}
