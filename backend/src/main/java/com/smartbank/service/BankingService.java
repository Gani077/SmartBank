package com.smartbank.service;
import com.smartbank.entity.*;
import com.smartbank.repository.*;
import com.smartbank.dto.response.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@Service
public class BankingService {
    private static final BigDecimal MAX=new BigDecimal("9999999999999.99");
    private final BankUserRepository users;
    private final BankAccountRepository accounts;
    private final BankTransactionRepository transactions;
    public BankingService(BankUserRepository users,BankAccountRepository accounts,BankTransactionRepository transactions){this.users=users;this.accounts=accounts;this.transactions=transactions;}
    private ResponseStatusException error(HttpStatus status,String reason){return new ResponseStatusException(status,reason);}
    private Long subject(String subject){try{return Long.valueOf(subject);}catch(NumberFormatException e){throw error(HttpStatus.UNAUTHORIZED,"Invalid session");}}
    private Long customer(String subject,boolean lock){
        Long id=subject(subject);
        var user=(lock?users.lockById(id):users.findById(id)).orElseThrow(()->error(HttpStatus.UNAUTHORIZED,"Invalid session"));
        if(!"CUSTOMER".equals(user.getRole())) throw error(HttpStatus.FORBIDDEN,"Customer role required");
        return id;
    }
    private Long ownId(Long user){return accounts.findIdByUserId(user).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Open a savings account first"));}
    private BankAccount locked(Long id){return accounts.lockById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Account not found"));}
    private void active(BankAccount a){if(!"ACTIVE".equals(a.getStatus()))throw error(HttpStatus.CONFLICT,"Account is inactive");}
    private LocalDateTime now(){return LocalDateTime.now(ZoneOffset.UTC);}
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public AccountResponse open(String subject){
        Long user=customer(subject,true);
        if(accounts.findIdByUserId(user).isPresent())throw error(HttpStatus.CONFLICT,"Savings account already exists");
        String number="SB"+UUID.randomUUID().toString().replace("-","").substring(0,18).toUpperCase(Locale.ROOT);
        return AccountResponse.from(accounts.saveAndFlush(new BankAccount(user,number,now())));
    }
    @Transactional(readOnly=true)
    public AccountResponse own(String subject){
        Long user=customer(subject,false);
        return AccountResponse.from(accounts.findByUserId(user).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Open a savings account first")));
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public TransactionResponse move(String subject,String type,BigDecimal amount,String requestKey,String recipient,String description){
        if(!Set.of("DEPOSIT","WITHDRAWAL","TRANSFER").contains(type))throw error(HttpStatus.BAD_REQUEST,"Invalid transaction type");
        if(amount==null||amount.signum()<=0||amount.scale()>2||amount.compareTo(MAX)>0)throw error(HttpStatus.BAD_REQUEST,"Invalid amount");
        amount=amount.setScale(2,RoundingMode.UNNECESSARY);
        if(requestKey==null||!requestKey.matches("[a-zA-Z0-9_-]{1,64}"))throw error(HttpStatus.BAD_REQUEST,"Invalid request key");
        // MySQL's default string collation is case-insensitive; normalize keys explicitly.
        requestKey=requestKey.toLowerCase(Locale.ROOT);
        description=description==null||description.isBlank()?null:description.strip();
        if(description!=null&&description.length()>255)throw error(HttpStatus.BAD_REQUEST,"Description too long");
        // Serialize operations and retries for a single initiating customer, even before account locks.
        Long user=customer(subject,true);
        Long own=ownId(user);
        Long source="DEPOSIT".equals(type)?null:own;
        Long dest="WITHDRAWAL".equals(type)?null:own;
        if("TRANSFER".equals(type)){
            if(recipient==null||!recipient.matches("(?i)SB[0-9a-f]{18}"))throw error(HttpStatus.BAD_REQUEST,"Invalid recipient account number");
            dest=accounts.findIdByAccountNumber(recipient.toUpperCase(Locale.ROOT)).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Recipient account not found"));
            if(own.equals(dest))throw error(HttpStatus.BAD_REQUEST,"Cannot transfer to own account");
        }
        var previous=transactions.findByInitiatedByAndRequestKey(user,requestKey);
        if(previous.isPresent()){
            var t=previous.get();
            if(!type.equals(t.getTransactionType())||amount.compareTo(t.getAmount())!=0||!Objects.equals(source,t.getSourceAccountId())||!Objects.equals(dest,t.getDestinationAccountId())||!Objects.equals(description,t.getDescription()))
                throw error(HttpStatus.CONFLICT,"Request key already used for different transaction");
            return TransactionResponse.from(t);
        }
        // Lock by ascending primary key, regardless of transfer direction.
        var ids=new TreeSet<Long>(); if(source!=null)ids.add(source); if(dest!=null)ids.add(dest);
        var held=new HashMap<Long,BankAccount>();
        for(Long id:ids){var a=locked(id);active(a);held.put(id,a);}
        if(!user.equals(held.get(own).getUserId()))throw error(HttpStatus.FORBIDDEN,"Account ownership required");
        if(source!=null&&held.get(source).getBalance().compareTo(amount)<0)throw error(HttpStatus.CONFLICT,"Insufficient balance");
        if(dest!=null&&held.get(dest).getBalance().add(amount).compareTo(MAX)>0)throw error(HttpStatus.CONFLICT,"Balance limit exceeded");
        if(source!=null){var a=held.get(source);a.changeBalance(a.getBalance().subtract(amount));}
        if(dest!=null){var a=held.get(dest);a.changeBalance(a.getBalance().add(amount));}
        var row=new BankTransaction(UUID.randomUUID().toString(),user,source,dest,type,amount,description,requestKey,now());
        return TransactionResponse.from(transactions.saveAndFlush(row));
    }
    @Transactional(readOnly=true)
    public HistoryResponse history(String subject,int page,int size){
        if(page<0||page>100000||size<1||size>100)throw error(HttpStatus.BAD_REQUEST,"Invalid pagination");
        Long id=ownId(customer(subject,false));
        var result=transactions.history(id,PageRequest.of(page,size,Sort.by(Sort.Order.desc("createdAt"),Sort.Order.desc("id"))));
        return new HistoryResponse(result.getContent().stream().map(TransactionResponse::from).toList(),page,size,result.getTotalElements(),result.getTotalPages());
    }
    @Transactional(readOnly=true)
    public TransactionResponse receipt(String subject,String reference){
        Long id=ownId(customer(subject,false));
        return transactions.receipt(id,reference).map(TransactionResponse::from).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Transaction not found"));
    }
}
