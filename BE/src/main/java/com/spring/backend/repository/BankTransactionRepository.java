package com.spring.backend.repository;

import com.spring.backend.entity.BankTransactionEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BankTransactionRepository extends JpaRepository<BankTransactionEntity, Long> {

  Optional<BankTransactionEntity> findByTransactionId(String transactionId);

  boolean existsByTransactionId(String transactionId);
}
