package com.smartbank.controller;
import com.smartbank.service.PortfolioService;
import com.smartbank.dto.response.UserResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1")
public class PortfolioController {
    private final PortfolioService service;
    public PortfolioController(PortfolioService service){this.service=service;}
    public record Profile(@NotBlank @Size(max=100) String fullName){}
    public record Beneficiary(@NotBlank @Pattern(regexp="(?i)SB[0-9a-f]{18}") String accountNumber,@NotBlank @Size(max=100) String nickname){}
    public record Status(@NotNull @Pattern(regexp="ACTIVE|INACTIVE") String status){}
    @PatchMapping("/users/me") public UserResponse profile(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Profile r){return service.updateProfile(jwt.getSubject(),r.fullName());}
    @GetMapping("/beneficiaries") public Object beneficiaries(@AuthenticationPrincipal Jwt jwt){return service.beneficiaries(jwt.getSubject());}
    @PostMapping("/beneficiaries") @ResponseStatus(HttpStatus.CREATED) public Object add(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Beneficiary r){return service.addBeneficiary(jwt.getSubject(),r.accountNumber(),r.nickname());}
    @DeleteMapping("/beneficiaries/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void remove(@AuthenticationPrincipal Jwt jwt,@PathVariable long id){service.deleteBeneficiary(jwt.getSubject(),id);}
    @GetMapping("/reports/summary") public Object summary(@AuthenticationPrincipal Jwt jwt){return service.summary(jwt.getSubject());}
    @GetMapping("/reports/trends") public Object trends(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="day") String period){return service.trends(jwt.getSubject(),false,period);}
    @GetMapping("/reports/history") public Object history(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) String type,@RequestParam(required=false) String from,@RequestParam(required=false) String to,@RequestParam(required=false) String reference,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.history(jwt.getSubject(),false,type,from,to,reference,page,size);}
    @GetMapping("/admin/summary") public Object adminSummary(@AuthenticationPrincipal Jwt jwt){return service.adminSummary(jwt.getSubject());}
    @GetMapping("/admin/customers") public Object customers(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="") String search,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.adminCustomers(jwt.getSubject(),search,page,size);}
    @GetMapping("/admin/accounts") public Object accounts(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.adminAccounts(jwt.getSubject(),page,size);}
    @PatchMapping("/admin/accounts/{id}/status") public Object status(@AuthenticationPrincipal Jwt jwt,@PathVariable long id,@Valid @RequestBody Status r){return service.setStatus(jwt.getSubject(),id,r.status());}
    @GetMapping("/admin/transactions") public Object allHistory(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) String type,@RequestParam(required=false) String from,@RequestParam(required=false) String to,@RequestParam(required=false) String reference,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.history(jwt.getSubject(),true,type,from,to,reference,page,size);}
    @GetMapping("/admin/audit") public Object audit(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.audit(jwt.getSubject(),page,size);}
    @GetMapping("/admin/trends") public Object adminTrends(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="day") String period){return service.trends(jwt.getSubject(),true,period);}
}
