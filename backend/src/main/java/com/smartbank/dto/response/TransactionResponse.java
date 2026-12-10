package com.smartbank.dto.response;
import com.smartbank.entity.BankTransaction;
import java.math.BigDecimal;
import java.time.*;
public record TransactionResponse(String referenceId,Long sourceAccountId,Long destinationAccountId,String transactionType,BigDecimal amount,String currency,String status,String description,Instant createdAt){
    public static TransactionResponse from(BankTransaction t){return new TransactionResponse(t.getReferenceId(),t.getSourceAccountId(),t.getDestinationAccountId(),t.getTransactionType(),t.getAmount(),"INR",t.getStatus(),t.getDescription(),t.getCreatedAt().toInstant(ZoneOffset.UTC));}
}
