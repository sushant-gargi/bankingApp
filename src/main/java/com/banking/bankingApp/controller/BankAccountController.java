package com.banking.bankingApp.controller;

import com.banking.bankingApp.dto.BankAccountDto;
import com.banking.bankingApp.dto.RaceConditionResultDto;
import com.banking.bankingApp.dto.TransferRequestDto;
import com.banking.bankingApp.service.BankAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class BankAccountController {

    private final BankAccountService bankAccountService;

    @PostMapping
    public ResponseEntity<BankAccountDto> createAccount(@RequestBody BankAccountDto bankAccountDto) {
        return new ResponseEntity<>(bankAccountService.createAccount(bankAccountDto), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<BankAccountDto> getAccount(@PathVariable Long id) {
        return ResponseEntity.ok(bankAccountService.getAccount(id));
    }

    @PutMapping("/{id}/deposit")
    public ResponseEntity<BankAccountDto> deposit(@PathVariable Long id,
                                                  @RequestParam BigDecimal amount) {
        return ResponseEntity.ok(bankAccountService.deposit(id, amount));
    }

    @PostMapping("/transfer")
    public ResponseEntity<String> transfer(@RequestBody TransferRequestDto transferRequestDto) {
        bankAccountService.transfer(transferRequestDto);
        return ResponseEntity.ok("Transfer successful");
    }

    @GetMapping("/simulate/read-committed/{accountId}")
    public ResponseEntity<RaceConditionResultDto> simulateReadCommitted(@PathVariable Long accountId) {
        return ResponseEntity.ok(bankAccountService.simulateReadCommitted(accountId));
    }

    @GetMapping("/simulate/repeatable-read/{accountId}")
    public ResponseEntity<RaceConditionResultDto> simulateRepeatableRead(@PathVariable Long accountId) {
        return ResponseEntity.ok(bankAccountService.simulateRepeatableRead(accountId));
    }

    @GetMapping("/simulate/serializable/{accountId}")
    public ResponseEntity<RaceConditionResultDto> simulateSerializable(@PathVariable Long accountId) {
        return ResponseEntity.ok(bankAccountService.simulateSerializable(accountId));
    }
}