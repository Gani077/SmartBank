package com.smartbank.repository;
import com.smartbank.entity.BankAccount;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface BankAccountRepository extends JpaRepository<BankAccount,Long> {
    Optional<BankAccount> findByUserId(Long userId);
    @Query("select a.id from BankAccount a where a.userId=:userId")
    Optional<Long> findIdByUserId(@Param("userId") Long userId);
    @Query("select a.id from BankAccount a where a.accountNumber=:number")
    Optional<Long> findIdByAccountNumber(@Param("number") String number);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from BankAccount a where a.id=:id")
    Optional<BankAccount> lockById(@Param("id") Long id);
}
