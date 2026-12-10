package com.smartbank.controller;
import com.smartbank.dto.request.*;
import com.smartbank.dto.response.*;
import com.smartbank.service.BankingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1")
public class BankingController {
    private final BankingService banking;
    public BankingController(BankingService banking){this.banking=banking;}
    @PostMapping("/accounts") @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse open(@AuthenticationPrincipal Jwt jwt){return banking.open(jwt.getSubject());}
    @GetMapping("/accounts/me")
    public AccountResponse own(@AuthenticationPrincipal Jwt jwt){return banking.own(jwt.getSubject());}
    @PostMapping("/transactions/deposit")
    public TransactionResponse deposit(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody MoneyRequest r){return banking.move(jwt.getSubject(),"DEPOSIT",r.amount(),r.requestKey(),null,r.description());}
    @PostMapping("/transactions/withdraw")
    public TransactionResponse withdraw(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody MoneyRequest r){return banking.move(jwt.getSubject(),"WITHDRAWAL",r.amount(),r.requestKey(),null,r.description());}
    @PostMapping("/transactions/transfer")
    public TransactionResponse transfer(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody TransferRequest r){return banking.move(jwt.getSubject(),"TRANSFER",r.amount(),r.requestKey(),r.destinationAccountNumber(),r.description());}
    @GetMapping("/transactions")
    public HistoryResponse history(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return banking.history(jwt.getSubject(),page,size);}
    @GetMapping("/transactions/{reference}")
    public TransactionResponse receipt(@AuthenticationPrincipal Jwt jwt,@PathVariable String reference){return banking.receipt(jwt.getSubject(),reference);}
}
