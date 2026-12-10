package com.smartbank.controller;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/faq")
public class FaqController {
    public record Question(@NotBlank @Size(max=300) String question){}
    @PostMapping public Map<String,String> answer(@Valid @RequestBody Question request){
        String q=request.question().toLowerCase(Locale.ROOT);String a;
        if(q.contains("real")||q.contains("upi")||q.contains("payment"))a="SmartBank is an educational simulation. No real funds, UPI, bank accounts or payment integrations are supported.";
        else if(q.contains("password")||q.contains("reset"))a="Passwords are hashed with BCrypt. Use the demo credentials you chose. Password recovery is not implemented. Never share credentials with the assistant.";
        else if(q.contains("transfer")||q.contains("beneficiar"))a="Open your savings account, add simulated funds, and enter another SmartBank account number. Saved beneficiaries are shortcuts. Transfers require sufficient funds and two active accounts.";
        else if(q.contains("withdraw"))a="Use Withdraw with a positive amount up to your available simulated balance. Inactive accounts cannot move funds.";
        else if(q.contains("deposit"))a="Use Deposit to add simulated INR to your active savings account. This is not a real payment.";
        else if(q.contains("receipt")||q.contains("history")||q.contains("statement"))a="Open History to filter transactions and view or print an authorized receipt. The browser print dialog can save a PDF.";
        else if(q.contains("token")||q.contains("login")||q.contains("session"))a="Log in with your demo email and password. JWT sessions last 15 minutes; log in again when expired.";
        else if(q.contains("account")||q.contains("balance"))a="Each customer can open one demo savings account, initially with zero INR. The dashboard displays balance and activity.";
        else a="I can answer SmartBank application FAQs about accounts, deposits, withdrawals, transfers, beneficiaries, receipts and login. I cannot access or change your banking data.";
        return Map.of("answer",a,"mode","OFFLINE_FAQ");
    }
}
