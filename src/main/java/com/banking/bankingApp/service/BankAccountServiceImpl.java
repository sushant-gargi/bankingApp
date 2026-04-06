package com.banking.bankingApp.service;

import com.banking.bankingApp.dto.BankAccountDto;
import com.banking.bankingApp.dto.RaceConditionResultDto;
import com.banking.bankingApp.dto.TransferRequestDto;
import com.banking.bankingApp.entity.BankAccount;
import com.banking.bankingApp.entity.TransactionRecord;
import com.banking.bankingApp.exceptions.InsufficientBalanceException;
import com.banking.bankingApp.exceptions.ResourceNotFoundException;
import com.banking.bankingApp.repository.BankAccountRepository;
import com.banking.bankingApp.repository.TransactionRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class BankAccountServiceImpl implements BankAccountService {

    private final BankAccountRepository bankAccountRepository;
    private final TransactionRecordRepository transactionRecordRepository;
    private final DebitService debitService;

    @Override
    @Transactional
    public BankAccountDto createAccount(BankAccountDto bankAccountDto) {
        log.info("Creating account for: {}", bankAccountDto.getOwnerName());
        BankAccount account = BankAccount.builder()
                .ownerName(bankAccountDto.getOwnerName())
                .balance(bankAccountDto.getBalance())
                .build();
        BankAccount saved = bankAccountRepository.save(account);
        return mapToDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public BankAccountDto getAccount(Long id) {
        BankAccount account = bankAccountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id: " + id));
        return mapToDto(account);
    }

    @Override
    @Transactional
    public BankAccountDto deposit(Long id, BigDecimal amount) {
        log.info("Depositing {} to account {}", amount, id);
        BankAccount account = bankAccountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id: " + id));
        account.setBalance(account.getBalance().add(amount));
        return mapToDto(bankAccountRepository.save(account));
    }

    @Override
    @Transactional
    public void transfer(TransferRequestDto transferRequestDto) {
        log.info("Transferring {} from account {} to account {}",
                transferRequestDto.getAmount(),
                transferRequestDto.getFromAccountId(),
                transferRequestDto.getToAccountId());

        BankAccount fromAccount = bankAccountRepository.findByIdWithLock(transferRequestDto.getFromAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("Source account not found"));

        BankAccount toAccount = bankAccountRepository.findByIdWithLock(transferRequestDto.getToAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("Destination account not found"));

        if (fromAccount.getBalance().compareTo(transferRequestDto.getAmount()) < 0) {
            throw new InsufficientBalanceException("Insufficient balance in account: "
                    + transferRequestDto.getFromAccountId());
        }

        fromAccount.setBalance(fromAccount.getBalance().subtract(transferRequestDto.getAmount()));
        toAccount.setBalance(toAccount.getBalance().add(transferRequestDto.getAmount()));

        bankAccountRepository.save(fromAccount);
        bankAccountRepository.save(toAccount);

        transactionRecordRepository.save(TransactionRecord.builder()
                .fromAccountId(transferRequestDto.getFromAccountId())
                .toAccountId(transferRequestDto.getToAccountId())
                .amount(transferRequestDto.getAmount())
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build());

        log.info("Transfer successful");
    }

    @Override
    public RaceConditionResultDto simulateReadCommitted(Long accountId) {
        log.info("Simulating READ_COMMITTED race condition on account {}", accountId);

        BigDecimal balanceBefore = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"))
                .getBalance();

        AtomicInteger success = new AtomicInteger(0);
        AtomicInteger failed = new AtomicInteger(0);
        int threads = 5;
        CountDownLatch latch = new CountDownLatch(threads);
        ExecutorService executor = Executors.newFixedThreadPool(threads);

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                try {
                    debitService.debitReadCommitted(accountId, BigDecimal.valueOf(100));
                    success.incrementAndGet();
                } catch (Exception e) {
                    log.warn("READ_COMMITTED thread failed: {}", e.getMessage());
                    failed.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        try { latch.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        executor.shutdown();

        BigDecimal balanceAfter = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"))
                .getBalance();

        return RaceConditionResultDto.builder()
                .isolationLevel("READ_COMMITTED")
                .balanceBefore(balanceBefore)
                .balanceAfter(balanceAfter)
                .successfulTransactions(success.get())
                .failedTransactions(failed.get())
                .explanation("READ_COMMITTED prevents dirty reads. " +
                        "Each transaction only sees committed data. " +
                        "Concurrent debits may cause lost updates without pessimistic locking.")
                .build();
    }

    @Override
    public RaceConditionResultDto simulateRepeatableRead(Long accountId) {
        log.info("Simulating REPEATABLE_READ race condition on account {}", accountId);

        BigDecimal balanceBefore = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"))
                .getBalance();

        AtomicInteger success = new AtomicInteger(0);
        AtomicInteger failed = new AtomicInteger(0);
        int threads = 5;
        CountDownLatch latch = new CountDownLatch(threads);
        ExecutorService executor = Executors.newFixedThreadPool(threads);

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                try {
                    debitService.debitRepeatableRead(accountId, BigDecimal.valueOf(100));
                    success.incrementAndGet();
                } catch (Exception e) {
                    log.warn("REPEATABLE_READ thread failed: {}", e.getMessage());
                    failed.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        try { latch.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        executor.shutdown();

        BigDecimal balanceAfter = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"))
                .getBalance();

        return RaceConditionResultDto.builder()
                .isolationLevel("REPEATABLE_READ")
                .balanceBefore(balanceBefore)
                .balanceAfter(balanceAfter)
                .successfulTransactions(success.get())
                .failedTransactions(failed.get())
                .explanation("REPEATABLE_READ ensures that if you read a row twice " +
                        "in the same transaction, you get the same value both times. " +
                        "Prevents non-repeatable reads. Some concurrent writes may fail with version conflicts.")
                .build();
    }

    @Override
    public RaceConditionResultDto simulateSerializable(Long accountId) {
        log.info("Simulating SERIALIZABLE race condition on account {}", accountId);

        BigDecimal balanceBefore = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"))
                .getBalance();

        AtomicInteger success = new AtomicInteger(0);
        AtomicInteger failed = new AtomicInteger(0);
        int threads = 5;
        CountDownLatch latch = new CountDownLatch(threads);
        ExecutorService executor = Executors.newFixedThreadPool(threads);

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                try {
                    debitService.debitSerializable(accountId, BigDecimal.valueOf(100));
                    success.incrementAndGet();
                } catch (Exception e) {
                    log.warn("SERIALIZABLE thread failed: {}", e.getMessage());
                    failed.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        try { latch.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        executor.shutdown();

        BigDecimal balanceAfter = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"))
                .getBalance();

        return RaceConditionResultDto.builder()
                .isolationLevel("SERIALIZABLE")
                .balanceBefore(balanceBefore)
                .balanceAfter(balanceAfter)
                .successfulTransactions(success.get())
                .failedTransactions(failed.get())
                .explanation("SERIALIZABLE is the strictest level. Transactions execute " +
                        "as if they were sequential. Prevents dirty reads, non-repeatable reads " +
                        "and phantom reads. Highest safety, most failures under concurrency.")
                .build();
    }

    private BankAccountDto mapToDto(BankAccount account) {
        BankAccountDto dto = new BankAccountDto();
        dto.setId(account.getId());
        dto.setOwnerName(account.getOwnerName());
        dto.setBalance(account.getBalance());
        return dto;
    }
}