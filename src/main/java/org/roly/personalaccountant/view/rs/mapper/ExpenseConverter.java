package org.roly.personalaccountant.view.rs.mapper;

import java.util.List;
import org.roly.personalaccountant.domain.model.dto.MonthSummary;
import org.roly.personalaccountant.view.rs.dto.ExpenseResult;
import org.springframework.stereotype.Service;

@Service
public class ExpenseConverter {

    public ExpenseResult convert(MonthSummary summary) {
        return new ExpenseResult(summary.expenseName(), summary.cashLeft());
    }

    public List<ExpenseResult> convertToList(List<MonthSummary> summaries) {
        return summaries.stream()
                .map(this::convert)
                .toList();
    }

}
