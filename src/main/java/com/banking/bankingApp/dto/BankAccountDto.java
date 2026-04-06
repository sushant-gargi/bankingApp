package com.banking.bankingApp.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class BankAccountDto {
    private Long id;
    private String ownerName;
    private BigDecimal balance;
}