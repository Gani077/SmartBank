package com.smartbank.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Entity
@Table(name="transactions")
public class BankTransaction {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="reference_id",nullable=false,unique=true,length=50) private String referenceId;
    @Column(name="initiated_by",nullable=false) private Long initiatedBy;
    @Column(name="source_account_id") private Long sourceAccountId;
    @Column(name="destination_account_id") private Long destinationAccountId;
    @Column(name="transaction_type",nullable=false,length=20) private String transactionType;
    @Column(nullable=false,precision=15,scale=2) private BigDecimal amount;
    @Column(nullable=false,length=20) private String status;
    @Column(length=255) private String description;
    @Column(name="request_key",nullable=false,length=64) private String requestKey;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
    protected BankTransaction() {}
    public BankTransaction(String reference,Long actor,Long source,Long dest,String type,BigDecimal amount,String description,String key,LocalDateTime now){
        this.referenceId=reference; this.initiatedBy=actor; this.sourceAccountId=source; this.destinationAccountId=dest;
        this.transactionType=type; this.amount=amount; this.description=description; this.requestKey=key; this.status="SUCCESS"; this.createdAt=now;
    }
    public Long getId(){return id;}
    public String getReferenceId(){return referenceId;}
    public Long getSourceAccountId(){return sourceAccountId;}
    public Long getDestinationAccountId(){return destinationAccountId;}
    public String getTransactionType(){return transactionType;}
    public BigDecimal getAmount(){return amount;}
    public String getStatus(){return status;}
    public String getDescription(){return description;}
    public LocalDateTime getCreatedAt(){return createdAt;}
}
