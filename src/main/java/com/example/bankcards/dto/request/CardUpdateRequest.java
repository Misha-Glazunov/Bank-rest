package com.example.bankcards.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDate;

@Data
public class CardUpdateRequest {

    @NotBlank(message = "Card holder name is required")
    @Size(max = 100, message = "Card holder name must be less than 100 characters")
    private String cardHolder;

    @NotNull(message = "Expiry date is required")
    private LocalDate expiryDate;
}