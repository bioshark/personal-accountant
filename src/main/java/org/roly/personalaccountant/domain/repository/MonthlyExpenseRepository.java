package org.roly.personalaccountant.domain.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.roly.personalaccountant.domain.model.dto.MonthSummary;
import org.roly.personalaccountant.domain.model.entity.MonthlyExpenseEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MonthlyExpenseRepository extends JpaRepository<MonthlyExpenseEntity, Long> {

    Optional<MonthlyExpenseEntity> findByYearAndMonth(int year, int month);

    @Query("""
            select new org.roly.personalaccountant.domain.model.dto.MonthSummary(
                m.year, m.month, m.expenseName, m.startDate, m.endDate, m.monthDone,
                (select sum(i.value) from IncomeEntity i where i.monthlyExpense = m),
                (select sum(f.amount) from PaymentEntity f where f.monthlyExpense = m and f.type = FIXED),
                (select sum(p.amount) from PaymentEntity p where p.monthlyExpense = m))
            from MonthlyExpenseEntity m
            order by m.startDate
            """)
    List<MonthSummary> findMonthSummaries();

    @Query("select m from MonthlyExpenseEntity m where :date >= m.startDate and :date <= m.endDate")
    Optional<MonthlyExpenseEntity> findByDateInRange(@Param("date") LocalDate date);

    @Query("""
            select (count(m) > 0)
            from MonthlyExpenseEntity m
            where (:id is null or m.id <> :id)
                and (
                    (:startDate < m.startDate and :endDate >= m.startDate)
                 or (:startDate <= m.endDate and :endDate >= m.endDate)
                 or (:startDate >= m.startDate and :endDate <= m.endDate)
            )
            """)
    boolean existsOverlappingMonth(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, @Param("id") Long id);

    @Query("""
            select m
            from  MonthlyExpenseEntity m
            join SavingEntity e on e.monthlyExpense.id = m.id
            where e.id = :id
            """)
    Optional<MonthlyExpenseEntity> findExpenseBySavingId(@Param("id") Long id);

    @Query("""
            select m
            from  MonthlyExpenseEntity m
            join PaymentEntity e on e.monthlyExpense.id = m.id
            where e.id = :id
            """)
    Optional<MonthlyExpenseEntity> findExpenseByPaymentId(@Param("id") Long id);

    @Query("""
            select m
            from  MonthlyExpenseEntity m
            join IncomeEntity e on e.monthlyExpense.id = m.id
            where e.id = :id
            """)
    Optional<MonthlyExpenseEntity> findExpenseByIncomeId(@Param("id") Long id);

    @Query("""
            select m
            from  MonthlyExpenseEntity m
            join PendingPaymentEntity e on e.monthlyExpense.id = m.id
            where e.id = :id
            """)
    Optional<MonthlyExpenseEntity> findExpenseByPendingId(@Param("id") Long id);
}
