package com.smartbank.controller;
import com.jayway.jsonpath.JsonPath;
import com.smartbank.config.SecurityConfig;
import com.smartbank.entity.BankUser;
import com.smartbank.repository.BankUserRepository;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import static org.assertj.core.api.Assertions.assertThat;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class PortfolioControllerTest {
    @LocalServerPort int port;
    @Autowired BankUserRepository users;
    @Autowired JdbcTemplate db;
    @Autowired JwtEncoder encoder;
    final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    final List<Long> fixtures=new ArrayList<>();
    record Actor(Long id,String token){}
    Actor actor(String role){var u=users.saveAndFlush(new BankUser("Portfolio Fixture","portfolio-test-"+UUID.randomUUID()+"@example.invalid","TEST_ONLY",role,LocalDateTime.now(ZoneOffset.UTC)));fixtures.add(u.getId());var now=Instant.now();var claims=JwtClaimsSet.builder().issuer(SecurityConfig.ISSUER).audience(List.of(SecurityConfig.AUDIENCE)).subject(u.getId().toString()).claim("role",role).issuedAt(now).expiresAt(now.plusSeconds(900)).build();return new Actor(u.getId(),encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue());}
    @AfterEach void cleanup(){for(Long id:fixtures)db.update("DELETE FROM audit_logs WHERE actor_user_id=?",id);for(Long id:fixtures)db.update("DELETE FROM beneficiaries WHERE user_id=?",id);for(Long id:fixtures)db.update("DELETE FROM transactions WHERE initiated_by=?",id);for(Long id:fixtures)db.update("DELETE FROM accounts WHERE user_id=?",id);for(Long id:fixtures)db.update("DELETE FROM users WHERE id=?",id);}
    HttpResponse<String> call(Actor a,String method,String path,String body)throws Exception{var req=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/v1"+path)).timeout(Duration.ofSeconds(30));if(a!=null)req.header("Authorization","Bearer "+a.token());if(body!=null)req.header("Content-Type","application/json");return client.send(req.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());}
    HttpResponse<String> get(Actor a,String path)throws Exception{return call(a,"GET",path,null);}
    HttpResponse<String> open(Actor a)throws Exception{var r=call(a,"POST","/accounts",null);assertThat(r.statusCode()).isEqualTo(201);return r;}
    @Test void adminCanFreezeAndUnfreezeWithAuditButCustomerCannot()throws Exception{
        var customer=actor("CUSTOMER");var admin=actor("ADMIN");var a=open(customer);Number id=JsonPath.read(a.body(),"$.id");String path="/admin/accounts/"+id.longValue()+"/status";
        assertThat(get(customer,"/admin/summary").statusCode()).isEqualTo(403);
        assertThat(call(customer,"PATCH",path,"{\"status\":\"INACTIVE\"}").statusCode()).isEqualTo(403);
        assertThat(call(admin,"PATCH",path,"{\"status\":\"INACTIVE\"}").statusCode()).isEqualTo(200);
        assertThat(call(customer,"POST","/transactions/deposit","{\"amount\":10,\"requestKey\":\"frozen\"}").statusCode()).isEqualTo(409);
        assertThat(call(admin,"PATCH",path,"{\"status\":\"ACTIVE\"}").statusCode()).isEqualTo(200);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM audit_logs WHERE actor_user_id=? AND target_account_id=?",Integer.class,admin.id(),id.longValue())).isEqualTo(2);
        for(String p:List.of("/admin/summary","/admin/customers","/admin/accounts","/admin/transactions","/admin/audit","/admin/trends?period=month"))assertThat(get(admin,p).statusCode()).isEqualTo(200);
    }
    @Test void beneficiariesAreOwnedByCustomer()throws Exception{
        var a=actor("CUSTOMER");var b=actor("CUSTOMER");open(a);String number=JsonPath.read(open(b).body(),"$.accountNumber");String body="{\"accountNumber\":\""+number+"\",\"nickname\":\"Friend\"}";
        var added=call(a,"POST","/beneficiaries",body);assertThat(added.statusCode()).isEqualTo(201);Number id=JsonPath.read(added.body(),"$.id");String p="/beneficiaries/"+id.longValue();
        assertThat(call(a,"POST","/beneficiaries",body).statusCode()).isEqualTo(409);assertThat(call(b,"DELETE",p,null).statusCode()).isEqualTo(404);assertThat(get(a,"/beneficiaries").body()).contains(number);assertThat(get(b,"/beneficiaries").body()).isEqualTo("[]");assertThat(call(a,"DELETE",p,null).statusCode()).isEqualTo(204);
    }
    @Test void reportsAreScopedAndFilterable()throws Exception{
        var a=actor("CUSTOMER");var b=actor("CUSTOMER");open(a);open(b);assertThat(call(a,"POST","/transactions/deposit","{\"amount\":125,\"requestKey\":\"deposit\"}").statusCode()).isEqualTo(200);
        var s=get(a,"/reports/summary");assertThat(s.statusCode()).isEqualTo(200);Number incoming=JsonPath.read(s.body(),"$.incoming");assertThat(incoming.doubleValue()).isEqualTo(125.0);
        assertThat(JsonPath.<Integer>read(get(a,"/reports/history?type=DEPOSIT").body(),"$.totalElements")).isEqualTo(1);assertThat(JsonPath.<Integer>read(get(b,"/reports/history").body(),"$.totalElements")).isZero();assertThat(get(a,"/reports/trends?period=day").statusCode()).isEqualTo(200);
    }
    @Test void profileAndOfflineFaq()throws Exception{
        var a=actor("CUSTOMER");var r=call(a,"PATCH","/users/me","{\"fullName\":\"New Demo Name\"}");assertThat(r.statusCode()).isEqualTo(200);assertThat(get(a,"/users/me").body()).contains("New Demo Name");assertThat(call(a,"POST","/faq","{\"question\":\"Can I transfer real money?\"}").body()).contains("OFFLINE_FAQ","simulation");assertThat(call(null,"POST","/faq","{\"question\":\"Help\"}").statusCode()).isEqualTo(401);
    }
}
