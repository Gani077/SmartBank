package com.smartbank.service;

import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.smartbank.dto.response.UserResponse;
import com.smartbank.repository.BankUserRepository;
import com.smartbank.repository.BankAccountRepository;

@Service
public class PortfolioService {
    private final JdbcTemplate db;
    private final BankUserRepository users;
    private final BankAccountRepository accounts;
    public PortfolioService(JdbcTemplate db, BankUserRepository users, BankAccountRepository accounts){this.db=db;this.users=users;this.accounts=accounts;}
    private ResponseStatusException error(HttpStatus status,String message){return new ResponseStatusException(status,message);}
    private long actor(String subject,String role){
        long id;try{id=Long.parseLong(subject);}catch(NumberFormatException e){throw error(HttpStatus.UNAUTHORIZED,"Invalid session");}
        var u=users.findById(id).orElseThrow(()->error(HttpStatus.UNAUTHORIZED,"Invalid session"));
        if(role!=null&&!role.equals(u.getRole()))throw error(HttpStatus.FORBIDDEN,"Access denied");return id;
    }
    private long own(long user){return accounts.findIdByUserId(user).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Open a savings account first"));}
    private void page(int page,int size){if(page<0||page>100000||size<1||size>100)throw error(HttpStatus.BAD_REQUEST,"Invalid pagination");}
    private Timestamp utc(){return Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC));}
    private String type(String type){if(type==null||type.isBlank())return null;if(!Set.of("DEPOSIT","WITHDRAWAL","TRANSFER").contains(type))throw error(HttpStatus.BAD_REQUEST,"Invalid transaction type");return type;}
    @Transactional
    public UserResponse updateProfile(String subject,String name){long id=actor(subject,null);db.update("UPDATE users SET full_name=?, updated_at=? WHERE id=?",name.strip(),utc(),id);return db.queryForObject("SELECT id,full_name,email,role FROM users WHERE id=?",(rs,n)->new UserResponse(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4)),id);}
    @Transactional(readOnly=true)
    public List<Map<String,Object>> beneficiaries(String subject){return db.queryForList("SELECT b.id,b.nickname,a.account_number,a.status FROM beneficiaries b JOIN accounts a ON a.id=b.beneficiary_account_id WHERE b.user_id=? ORDER BY b.id DESC LIMIT 100",actor(subject,"CUSTOMER"));}
    @Transactional
    public Map<String,Object> addBeneficiary(String subject,String number,String nickname){
        long user=actor(subject,"CUSTOMER");users.lockById(user).orElseThrow();
        long own=own(user);long target=accounts.findIdByAccountNumber(number.toUpperCase(Locale.ROOT)).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Recipient account not found"));
        if(own==target)throw error(HttpStatus.BAD_REQUEST,"Cannot add own account");
        if(db.queryForObject("SELECT COUNT(*) FROM beneficiaries WHERE user_id=? AND beneficiary_account_id=?",Long.class,user,target)>0)throw error(HttpStatus.CONFLICT,"Beneficiary already exists");
        if(db.queryForObject("SELECT COUNT(*) FROM beneficiaries WHERE user_id=?",Long.class,user)>=100)throw error(HttpStatus.CONFLICT,"Beneficiary limit reached");
        db.update("INSERT INTO beneficiaries (user_id,beneficiary_account_id,nickname,created_at) VALUES (?,?,?,?)",user,target,nickname.strip(),utc());
        return db.queryForMap("SELECT b.id,b.nickname,a.account_number,a.status FROM beneficiaries b JOIN accounts a ON a.id=b.beneficiary_account_id WHERE b.user_id=? AND b.beneficiary_account_id=?",user,target);
    }
    @Transactional
    public void deleteBeneficiary(String subject,long id){if(db.update("DELETE FROM beneficiaries WHERE user_id=? AND id=?",actor(subject,"CUSTOMER"),id)==0)throw error(HttpStatus.NOT_FOUND,"Beneficiary not found");}
    @Transactional(readOnly=true)
    public Map<String,Object> summary(String subject){long id=own(actor(subject,"CUSTOMER"));return db.queryForMap("""
        SELECT COALESCE(SUM(CASE WHEN destination_account_id=? THEN amount ELSE 0 END),0) AS incoming,
        COALESCE(SUM(CASE WHEN source_account_id=? THEN amount ELSE 0 END),0) AS outgoing,
        COUNT(*) AS transaction_count FROM transactions WHERE source_account_id=? OR destination_account_id=?
        """,id,id,id,id);}
    @Transactional(readOnly=true)
    public Map<String,Object> history(String subject,boolean admin,String kind,String from,String to,String reference,int page,int size){
        page(page,size);long user=actor(subject,admin?"ADMIN":"CUSTOMER");StringBuilder where=new StringBuilder(" WHERE 1=1");List<Object> params=new ArrayList<>();
        if(!admin){long id=own(user);where.append(" AND (source_account_id=? OR destination_account_id=?)");params.add(id);params.add(id);}
        String t=type(kind);if(t!=null){where.append(" AND transaction_type=?");params.add(t);}
        try{if(from!=null&&!from.isBlank()){where.append(" AND created_at>=?");params.add(Timestamp.valueOf(LocalDate.parse(from).atStartOfDay()));}if(to!=null&&!to.isBlank()){where.append(" AND created_at<?");params.add(Timestamp.valueOf(LocalDate.parse(to).plusDays(1).atStartOfDay()));}}catch(DateTimeException|IllegalArgumentException e){throw error(HttpStatus.BAD_REQUEST,"Invalid date (use YYYY-MM-DD)");}
        if(reference!=null&&!reference.isBlank()){if(reference.length()>50)throw error(HttpStatus.BAD_REQUEST,"Invalid reference");where.append(" AND reference_id=?");params.add(reference.strip());}
        long count=db.queryForObject("SELECT COUNT(*) FROM transactions"+where,Long.class,params.toArray());params.add(size);params.add((long)page*size);
        var rows=db.queryForList("SELECT reference_id,source_account_id,destination_account_id,transaction_type,amount,status,description,created_at FROM transactions"+where+" ORDER BY created_at DESC,id DESC LIMIT ? OFFSET ?",params.toArray());
        return Map.of("content",rows,"page",page,"size",size,"totalElements",count,"totalPages",(count+size-1)/size);
    }
    @Transactional(readOnly=true)
    public Map<String,Object> adminSummary(String subject){actor(subject,"ADMIN");return Map.of("customers",db.queryForObject("SELECT COUNT(*) FROM users WHERE role='CUSTOMER'",Long.class),"accounts",db.queryForObject("SELECT COUNT(*) FROM accounts",Long.class),"active",db.queryForObject("SELECT COUNT(*) FROM accounts WHERE status='ACTIVE'",Long.class),"transactions",db.queryForObject("SELECT COUNT(*) FROM transactions",Long.class),"total_balance",db.queryForObject("SELECT COALESCE(SUM(balance),0) FROM accounts",java.math.BigDecimal.class));}
    @Transactional(readOnly=true)
    public List<Map<String,Object>> adminCustomers(String subject,String search,int page,int size){actor(subject,"ADMIN");page(page,size);String q=search==null?"":search.strip().toLowerCase(Locale.ROOT);if(q.length()>150)throw error(HttpStatus.BAD_REQUEST,"Search too long");return db.queryForList("SELECT id,full_name,email,created_at FROM users WHERE role='CUSTOMER' AND (LOWER(full_name) LIKE ? OR LOWER(email) LIKE ?) ORDER BY id DESC LIMIT ? OFFSET ?","%"+q+"%","%"+q+"%",size,(long)page*size);}
    @Transactional(readOnly=true)
    public List<Map<String,Object>> adminAccounts(String subject,int page,int size){actor(subject,"ADMIN");page(page,size);return db.queryForList("SELECT a.id,a.account_number,a.balance,a.status,u.full_name FROM accounts a JOIN users u ON u.id=a.user_id ORDER BY a.id DESC LIMIT ? OFFSET ?",size,(long)page*size);}
    @Transactional
    public Map<String,Object> setStatus(String subject,long id,String status){long admin=actor(subject,"ADMIN");if(!Set.of("ACTIVE","INACTIVE").contains(status))throw error(HttpStatus.BAD_REQUEST,"Invalid status");var account=accounts.lockById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Account not found"));if(!status.equals(account.getStatus())){account.changeStatus(status);accounts.saveAndFlush(account);db.update("INSERT INTO audit_logs (actor_user_id,target_account_id,action,created_at) VALUES (?,?,?,?)",admin,id,"ACCOUNT_"+status,utc());}return Map.of("id",id,"status",status);}
    @Transactional(readOnly=true)
    public List<Map<String,Object>> audit(String subject,int page,int size){actor(subject,"ADMIN");page(page,size);return db.queryForList("SELECT id,actor_user_id,target_account_id,action,created_at FROM audit_logs ORDER BY id DESC LIMIT ? OFFSET ?",size,(long)page*size);}
    @Transactional(readOnly=true)
    public List<Map<String,Object>> trends(String subject,boolean admin,String period){long user=actor(subject,admin?"ADMIN":"CUSTOMER");String group;int days;if("month".equals(period)){group="EXTRACT(YEAR FROM created_at),EXTRACT(MONTH FROM created_at)";days=366;}else if("day".equals(period)){group="CAST(created_at AS DATE)";days=30;}else throw error(HttpStatus.BAD_REQUEST,"Invalid period");String select="month".equals(period)?"EXTRACT(YEAR FROM created_at) AS yr,EXTRACT(MONTH FROM created_at) AS mo":"CAST(created_at AS DATE) AS activity_date";List<Object> args=new ArrayList<>();args.add(Timestamp.valueOf(LocalDate.now(ZoneOffset.UTC).minusDays(days-1).atStartOfDay()));String filter=" WHERE created_at>=?";if(!admin){long id=own(user);filter+=" AND (source_account_id=? OR destination_account_id=?)";args.add(id);args.add(id);}return db.queryForList("SELECT "+select+",COUNT(*) AS transaction_count,SUM(amount) AS volume FROM transactions"+filter+" GROUP BY "+group+" ORDER BY "+group,args.toArray());}
}
