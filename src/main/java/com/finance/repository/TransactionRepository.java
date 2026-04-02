package com.finance.repository;

import com.finance.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // Find all non-deleted transactions
    List<Transaction> findByDeletedFalse();

    // Filter by type
    List<Transaction> findByTypeAndDeletedFalse(Transaction.Type type);

    // Filter by category
    List<Transaction> findByCategoryIgnoreCaseAndDeletedFalse(String category);

    // Filter by date range
    List<Transaction> findByDateBetweenAndDeletedFalse(LocalDate startDate, LocalDate endDate);

    // Filter by type and date range
    List<Transaction> findByTypeAndDateBetweenAndDeletedFalse(
            Transaction.Type type, LocalDate startDate, LocalDate endDate);

    // Total income
    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.type = 'INCOME' AND t.deleted = false")
    BigDecimal getTotalIncome();

    // Total expense
    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.type = 'EXPENSE' AND t.deleted = false")
    BigDecimal getTotalExpense();

    // Category-wise totals
    @Query("SELECT t.category, t.type, SUM(t.amount) FROM Transaction t WHERE t.deleted = false GROUP BY t.category, t.type ORDER BY t.category")
    List<Object[]> getCategoryWiseTotals();

    // Monthly trends
    @Query("SELECT FUNCTION('MONTH', t.date), FUNCTION('YEAR', t.date), t.type, SUM(t.amount) " +
           "FROM Transaction t WHERE t.deleted = false " +
           "GROUP BY FUNCTION('YEAR', t.date), FUNCTION('MONTH', t.date), t.type " +
           "ORDER BY FUNCTION('YEAR', t.date), FUNCTION('MONTH', t.date)")
    List<Object[]> getMonthlyTrends();

    // Recent transactions
    List<Transaction> findTop5ByDeletedFalseOrderByDateDesc();
}
