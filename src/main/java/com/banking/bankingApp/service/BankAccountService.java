package com.banking.bankingApp.service;

import com.banking.bankingApp.dto.BankAccountDto;
import com.banking.bankingApp.dto.RaceConditionResultDto;
import com.banking.bankingApp.dto.TransferRequestDto;

public interface BankAccountService {
    BankAccountDto createAccount(BankAccountDto bankAccountDto);
    BankAccountDto getAccount(Long id);
    BankAccountDto deposit(Long id, java.math.BigDecimal amount);
    RaceConditionResultDto simulateReadCommitted(Long accountId);
    RaceConditionResultDto simulateRepeatableRead(Long accountId);
    RaceConditionResultDto simulateSerializable(Long accountId);
    void transfer(TransferRequestDto transferRequestDto);
}