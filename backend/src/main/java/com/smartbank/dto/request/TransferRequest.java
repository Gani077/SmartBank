package com.smartbank.dto.request;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record TransferRequest(@NotNull @DecimalMin("0.01") @Digits(integer=13,fraction=2) BigDecimal amount,
    @NotBlank @Pattern(regexp="[a-zA-Z0-9_-]{1,64}") String requestKey,
    @NotBlank @Pattern(regexp="(?i)SB[0-9a-f]{18}") String destinationAccountNumber,
    @Size(max=255) String description) {}
