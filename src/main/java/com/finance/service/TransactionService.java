package com.finance.service;

import com.finance.model.Transaction;
import com.finance.model.User;
import com.finance.repository.TransactionRepository;
import com.finance.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public TransactionService(TransactionRepository transactionRepository,
                               UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    // ─── CRUD Operations ────────────────────────────────────────────

    public List<Transaction> getAllTransactions() {
        return transactionRepository.findByDeletedFalse();
    }

    public Optional<Transaction> getTransactionById(Long id) {
        return transactionRepository.findById(id)
                .filter(t -> !t.isDeleted());
    }

    public Transaction createTransaction(Transaction transaction, Long createdByUserId) {
        User user = userRepository.findById(createdByUserId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + createdByUserId));
        transaction.setCreatedBy(user);
        return transactionRepository.save(transaction);
    }

    public Transaction updateTransaction(Long id, Transaction updatedData) {
        Transaction existing = transactionRepository.findById(id)
                .filter(t -> !t.isDeleted())
                .orElseThrow(() -> new RuntimeException("Transaction not found with ID: " + id));

        if (updatedData.getAmount() != null) existing.setAmount(updatedData.getAmount());
        if (updatedData.getType() != null) existing.setType(updatedData.getType());
        if (updatedData.getCategory() != null) existing.setCategory(updatedData.getCategory());
        if (updatedData.getDate() != null) existing.setDate(updatedData.getDate());
        if (updatedData.getNotes() != null) existing.setNotes(updatedData.getNotes());

        return transactionRepository.save(existing);
    }

    // Soft delete
    public void deleteTransaction(Long id) {
        Transaction transaction = transactionRepository.findById(id)
                .filter(t -> !t.isDeleted())
                .orElseThrow(() -> new RuntimeException("Transaction not found with ID: " + id));
        transaction.setDeleted(true);
        transactionRepository.save(transaction);
    }

    // ─── Filtering ───────────────────────────────────────────────────

    public List<Transaction> getFilteredTransactions(String type, String category,
                                                      String startDate, String endDate) {
        // Filter by type only
        if (type != null && !type.isBlank() && (startDate == null && endDate == null)) {
            try {
                return transactionRepository.findByTypeAndDeletedFalse(
                        Transaction.Type.valueOf(type.toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid type. Must be INCOME or EXPENSE.");
            }
        }

        // Filter by category only
        if (category != null && !category.isBlank()) {
            return transactionRepository.findByCategoryIgnoreCaseAndDeletedFalse(category);
        }

        // Filter by date range
        if (startDate != null && endDate != null) {
            LocalDate start = LocalDate.parse(startDate);
            LocalDate end = LocalDate.parse(endDate);

            if (type != null && !type.isBlank()) {
                return transactionRepository.findByTypeAndDateBetweenAndDeletedFalse(
                        Transaction.Type.valueOf(type.toUpperCase()), start, end);
            }
            return transactionRepository.findByDateBetweenAndDeletedFalse(start, end);
        }

        return transactionRepository.findByDeletedFalse();
    }

    // ─── Dashboard Summary APIs ──────────────────────────────────────

    public Map<String, Object> getDashboardSummary() {
        BigDecimal totalIncome = transactionRepository.getTotalIncome();
        BigDecimal totalExpense = transactionRepository.getTotalExpense();
        BigDecimal netBalance = totalIncome.subtract(totalExpense);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalIncome", totalIncome);
        summary.put("totalExpense", totalExpense);
        summary.put("netBalance", netBalance);
        summary.put("recentTransactions", getRecentActivity());

        return summary;
    }

    public List<Map<String, Object>> getCategoryWiseTotals() {
        List<Object[]> results = transactionRepository.getCategoryWiseTotals();
        List<Map<String, Object>> categoryTotals = new ArrayList<>();

        for (Object[] row : results) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("category", row[0]);
            entry.put("type", row[1]);
            entry.put("total", row[2]);
            categoryTotals.add(entry);
        }
        return categoryTotals;
    }

    public List<Map<String, Object>> getMonthlyTrends() {
        List<Object[]> results = transactionRepository.getMonthlyTrends();
        List<Map<String, Object>> trends = new ArrayList<>();

        String[] monthNames = {"", "Jan", "Feb", "Mar", "Apr", "May", "Jun",
                                "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

        for (Object[] row : results) {
            Map<String, Object> entry = new LinkedHashMap<>();
            int month = ((Number) row[0]).intValue();
            int year  = ((Number) row[1]).intValue();
            entry.put("month", monthNames[month] + " " + year);
            entry.put("type", row[2]);
            entry.put("total", row[3]);
            trends.add(entry);
        }
        return trends;
    }

    public List<Transaction> getRecentActivity() {
        return transactionRepository.findTop5ByDeletedFalseOrderByDateDesc();
    }
}
