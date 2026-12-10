package com.smartbank.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Entity
@Table(name="accounts")
public class BankAccount {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="user_id",nullable=false,unique=true) private Long userId;
    @Column(name="account_number",nullable=false,unique=true,length=20) private String accountNumber;
    @Column(name="account_type",nullable=false,length=20) private String accountType;
    @Column(nullable=false,precision=15,scale=2) private BigDecimal balance;
    @Column(nullable=false,length=20) private String status;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
    protected BankAccount() {}
    public BankAccount(Long userId,String accountNumber,LocalDateTime now) {
        this.userId=userId; this.accountNumber=accountNumber; this.accountType="SAVINGS";
        this.balance=new BigDecimal("0.00"); this.status="ACTIVE"; this.createdAt=now;
    }
    public Long getId(){return id;}
    public Long getUserId(){return userId;}
    public String getAccountNumber(){return accountNumber;}
    public String getAccountType(){return accountType;}
    public BigDecimal getBalance(){return balance;}
    public String getStatus(){return status;}
    public LocalDateTime getCreatedAt(){return createdAt;}
    public void changeStatus(String newStatus){this.status=newStatus;}
    public void changeBalance(BigDecimal newBalance){this.balance=newBalance;}
}
