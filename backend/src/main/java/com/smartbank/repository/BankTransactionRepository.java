package com.smartbank.repository;
import com.smartbank.entity.BankTransaction;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface BankTransactionRepository extends JpaRepository<BankTransaction,Long> {
    Optional<BankTransaction> findByInitiatedByAndRequestKey(Long userId,String requestKey);
    @Query("select t from BankTransaction t where t.sourceAccountId=:id or t.destinationAccountId=:id")
    Page<BankTransaction> history(@Param("id") Long id,Pageable pageable);
    @Query("select t from BankTransaction t where t.referenceId=:ref and (t.sourceAccountId=:id or t.destinationAccountId=:id)")
    Optional<BankTransaction> receipt(@Param("id") Long id,@Param("ref") String reference);
}
