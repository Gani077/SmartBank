package com.smartbank.dto.response;
import com.smartbank.entity.BankAccount;
import java.math.BigDecimal;
import java.time.*;
public record AccountResponse(Long id,String accountNumber,String accountType,BigDecimal balance,String currency,String status,Instant createdAt){
    public static AccountResponse from(BankAccount a){return new AccountResponse(a.getId(),a.getAccountNumber(),a.getAccountType(),a.getBalance(),"INR",a.getStatus(),a.getCreatedAt().toInstant(ZoneOffset.UTC));}
}
