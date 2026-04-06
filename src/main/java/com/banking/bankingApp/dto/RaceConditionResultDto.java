package com.banking.bankingApp.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class RaceConditionResultDto {
    private String isolationLevel;
    private BigDecimal balanceBefore;
    private BigDecimal balanceAfter;
    private int successfulTransactions;
    private int failedTransactions;
    private String explanation;
}