package com.example.bankcards.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class TransferRequest {
    @NotBlank(message = "Source card number is required")
    private String fromCardNumber; // В маскированном формате

    @NotBlank(message = "Destination card number is required")
    private String toCardNumber; // В маскированном формате

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    @DecimalMax(value = "1000000", message = "Amount cannot exceed 1,000,000")
    private BigDecimal amount;

    private String description;
}