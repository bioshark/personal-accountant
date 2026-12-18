package org.roly.personalaccountant.domain.model.dto;

import java.math.BigDecimal;
import java.util.List;
import org.roly.personalaccountant.domain.model.entity.PendingPaymentEntity;

public record MonthDetail(MonthlyExpenses expense, List<PendingPaymentEntity> pendingPayments, BigDecimal totalPendingPayments,
                          BigDecimal fixedBudget, BigDecimal leisureBudget, BigDecimal savingBudget, BigDecimal projectedSpending) {

    public BigDecimal projectedCashLeft() {
        return expense.getStatistics().getCashTotal().subtract(projectedSpending);
    }
}
