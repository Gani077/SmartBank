package com.smartbank.dto.request;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record MoneyRequest(@NotNull @DecimalMin("0.01") @Digits(integer=13,fraction=2) BigDecimal amount,
    @NotBlank @Pattern(regexp="[a-zA-Z0-9_-]{1,64}") String requestKey,
    @Size(max=255) String description) {}
