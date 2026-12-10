package com.smartbank.controller;
import com.jayway.jsonpath.JsonPath;
import com.smartbank.config.SecurityConfig;
import com.smartbank.entity.BankUser;
import com.smartbank.repository.BankUserRepository;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import static org.assertj.core.api.Assertions.assertThat;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class BankingControllerTest {
    @LocalServerPort int port;
    @Autowired BankUserRepository users;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtEncoder encoder;
    private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final List<Long> fixtures=new ArrayList<>();
    private record Customer(Long id,String token){}
    private Customer user(String role){
        var u=users.saveAndFlush(new BankUser("Banking Integration Fixture","bank-test-"+UUID.randomUUID()+"@example.invalid","NOT_A_LOGIN_PASSWORD_HASH",role,LocalDateTime.now(ZoneOffset.UTC)));
        fixtures.add(u.getId());
        Instant now=Instant.now();
        var claims=JwtClaimsSet.builder().issuer(SecurityConfig.ISSUER).audience(List.of(SecurityConfig.AUDIENCE)).subject(u.getId().toString()).claim("role",role).issuedAt(now).expiresAt(now.plusSeconds(900)).build();
        return new Customer(u.getId(),encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue());
    }
    @AfterEach void cleanup(){
        // Only remove records initiated by uniquely generated test customers.
        for(Long id:fixtures)jdbc.update("DELETE FROM transactions WHERE initiated_by=?",id);
        for(Long id:fixtures)jdbc.update("DELETE FROM accounts WHERE user_id=?",id);
        for(Long id:fixtures)jdbc.update("DELETE FROM users WHERE id=?",id);
    }
    private HttpRequest request(Customer c,String method,String path,String body){
        var req=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/v1"+path)).timeout(Duration.ofSeconds(30));
        if(c!=null)req.header("Authorization","Bearer "+c.token());
        if(body!=null)req.header("Content-Type","application/json");
        return req.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body)).build();
    }
    private HttpResponse<String> call(Customer c,String method,String path,String body)throws Exception{return client.send(request(c,method,path,body),HttpResponse.BodyHandlers.ofString());}
    private HttpResponse<String> get(Customer c,String path)throws Exception{return call(c,"GET",path,null);}
    private HttpResponse<String> post(Customer c,String path,String body)throws Exception{return call(c,"POST",path,body);}
    private String money(String amount,String key){return "{\"amount\":"+amount+",\"requestKey\":\""+key+"\"}";}
    private String transfer(String amount,String key,String number){return "{\"amount\":"+amount+",\"requestKey\":\""+key+"\",\"destinationAccountNumber\":\""+number+"\"}";}
    private String field(HttpResponse<String> r,String path){return JsonPath.read(r.body(),path);}
    private String open(Customer c)throws Exception{var r=post(c,"/accounts",null);assertThat(r.statusCode()).isEqualTo(201);return field(r,"$.accountNumber");}
    private void balance(Customer c,String expected)throws Exception{
        var r=get(c,"/accounts/me");assertThat(r.statusCode()).isEqualTo(200);
        Object n=JsonPath.read(r.body(),"$.balance");assertThat(new BigDecimal(n.toString())).isEqualByComparingTo(expected);
    }
    @Test void accountStartsAtZeroAndOnePerCustomer()throws Exception{
        var c=user("CUSTOMER");assertThat(get(c,"/accounts/me").statusCode()).isEqualTo(404);
        assertThat(open(c)).matches("SB[0-9A-F]{18}");balance(c,"0.00");
        assertThat(post(c,"/accounts",null).statusCode()).isEqualTo(409);
    }
    @Test void depositWithdrawAndRejectInvalidOrInsufficientFunds()throws Exception{
        var c=user("CUSTOMER");open(c);
        assertThat(post(c,"/transactions/deposit",money("100.25","deposit")).statusCode()).isEqualTo(200);
        assertThat(post(c,"/transactions/withdraw",money("30.10","withdraw")).statusCode()).isEqualTo(200);
        assertThat(post(c,"/transactions/withdraw",money("100","too-much")).statusCode()).isEqualTo(409);
        assertThat(post(c,"/transactions/deposit",money("0","zero")).statusCode()).isEqualTo(400);
        assertThat(post(c,"/transactions/deposit",money("1.001","precision")).statusCode()).isEqualTo(400);
        balance(c,"70.15");
        Integer count=jdbc.queryForObject("SELECT COUNT(*) FROM transactions WHERE initiated_by=?",Integer.class,c.id());assertThat(count).isEqualTo(2);
    }
    @Test void transferVisibleToBothButNotUnrelatedCustomer()throws Exception{
        var a=user("CUSTOMER");var b=user("CUSTOMER");var stranger=user("CUSTOMER");String own=open(a),dest=open(b);open(stranger);
        assertThat(post(a,"/transactions/deposit",money("100","seed")).statusCode()).isEqualTo(200);
        assertThat(post(a,"/transactions/transfer",transfer("10","self",own)).statusCode()).isEqualTo(400);
        var r=post(a,"/transactions/transfer",transfer("35.50","send",dest));assertThat(r.statusCode()).isEqualTo(200);
        String ref=field(r,"$.referenceId");balance(a,"64.50");balance(b,"35.50");
        assertThat(get(a,"/transactions/"+ref).statusCode()).isEqualTo(200);
        assertThat(get(b,"/transactions/"+ref).statusCode()).isEqualTo(200);
        assertThat(get(stranger,"/transactions/"+ref).statusCode()).isEqualTo(404);
        var history=get(b,"/transactions?page=0&size=1");assertThat(history.statusCode()).isEqualTo(200);
        assertThat(field(history,"$.content[0].referenceId")).isEqualTo(ref);
    }
    @Test void idempotentRetriesAndPayloadConflict()throws Exception{
        var c=user("CUSTOMER");open(c);
        var first=post(c,"/transactions/deposit",money("10","same"));assertThat(first.statusCode()).isEqualTo(200);
        var again=post(c,"/transactions/deposit",money("10.00","SAME"));assertThat(again.statusCode()).isEqualTo(200);
        assertThat(field(again,"$.referenceId")).isEqualTo(field(first,"$.referenceId"));
        assertThat(post(c,"/transactions/deposit",money("11","same")).statusCode()).isEqualTo(409);balance(c,"10.00");
    }
    @Test void inactiveAccountAndBalanceLimitRejected()throws Exception{
        var c=user("CUSTOMER");open(c);
        assertThat(post(c,"/transactions/deposit",money("9999999999999.99","max")).statusCode()).isEqualTo(200);
        assertThat(post(c,"/transactions/deposit",money("0.01","overflow")).statusCode()).isEqualTo(409);
        jdbc.update("UPDATE accounts SET status='INACTIVE' WHERE user_id=?",c.id());
        assertThat(post(c,"/transactions/withdraw",money("1","inactive")).statusCode()).isEqualTo(409);
        balance(c,"9999999999999.99");
    }
    @Test void anonymousAndAdminCannotUseCustomerApis()throws Exception{
        assertThat(get(null,"/accounts/me").statusCode()).isEqualTo(401);
        assertThat(post(user("ADMIN"),"/accounts",null).statusCode()).isEqualTo(403);
    }
    @Test void concurrentWithdrawalsCannotOverdraw()throws Exception{
        var c=user("CUSTOMER");open(c);assertThat(post(c,"/transactions/deposit",money("100","seed")).statusCode()).isEqualTo(200);
        var f1=client.sendAsync(request(c,"POST","/transactions/withdraw",money("80","w1")),HttpResponse.BodyHandlers.ofString());
        var f2=client.sendAsync(request(c,"POST","/transactions/withdraw",money("80","w2")),HttpResponse.BodyHandlers.ofString());
        CompletableFuture.allOf(f1,f2).get(40,TimeUnit.SECONDS);
        assertThat(List.of(f1.join().statusCode(),f2.join().statusCode())).containsExactlyInAnyOrder(200,409);balance(c,"20.00");
    }
    @Test void concurrentDuplicateRequestsDebitOnlyOnce()throws Exception{
        var c=user("CUSTOMER");open(c);assertThat(post(c,"/transactions/deposit",money("100","seed")).statusCode()).isEqualTo(200);
        var f1=client.sendAsync(request(c,"POST","/transactions/withdraw",money("25","retry")),HttpResponse.BodyHandlers.ofString());
        var f2=client.sendAsync(request(c,"POST","/transactions/withdraw",money("25","retry")),HttpResponse.BodyHandlers.ofString());
        CompletableFuture.allOf(f1,f2).get(40,TimeUnit.SECONDS);
        var r1=f1.join();var r2=f2.join();assertThat(r1.statusCode()).isEqualTo(200);assertThat(r2.statusCode()).isEqualTo(200);
        assertThat(field(r1,"$.referenceId")).isEqualTo(field(r2,"$.referenceId"));balance(c,"75.00");
    }
}
