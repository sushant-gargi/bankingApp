package com.banking.bankingApp.service;

import com.banking.bankingApp.entity.BankAccount;
import com.banking.bankingApp.exceptions.InsufficientBalanceException;
import com.banking.bankingApp.exceptions.ResourceNotFoundException;
import com.banking.bankingApp.repository.BankAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class DebitService {

    private final BankAccountRepository bankAccountRepository;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void debitReadCommitted(Long accountId, BigDecimal amount) {
        BankAccount account = bankAccountRepository.findByIdWithLock(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance");
        }
        account.setBalance(account.getBalance().subtract(amount));
        bankAccountRepository.save(account);
        log.info("READ_COMMITTED debit successful. New balance: {}", account.getBalance());
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public void debitRepeatableRead(Long accountId, BigDecimal amount) {
        BankAccount account = bankAccountRepository.findByIdWithLock(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance");
        }
        account.setBalance(account.getBalance().subtract(amount));
        bankAccountRepository.save(account);
        log.info("REPEATABLE_READ debit successful. New balance: {}", account.getBalance());
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void debitSerializable(Long accountId, BigDecimal amount) {
        BankAccount account = bankAccountRepository.findByIdWithLock(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance");
        }
        account.setBalance(account.getBalance().subtract(amount));
        bankAccountRepository.save(account);
        log.info("SERIALIZABLE debit successful. New balance: {}", account.getBalance());
    }
}