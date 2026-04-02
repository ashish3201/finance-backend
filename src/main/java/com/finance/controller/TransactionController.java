package com.finance.controller;

import com.finance.middleware.AccessControlFilter;
import com.finance.model.Transaction;
import com.finance.model.User;
import com.finance.service.TransactionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    private User getCurrentUser(HttpServletRequest request) {
        return (User) request.getAttribute(AccessControlFilter.CURRENT_USER_ATTR);
    }

    private boolean isAdmin(User user) {
        return user.getRole() == User.Role.ADMIN;
    }

    private boolean isAnalystOrAbove(User user) {
        return user.getRole() == User.Role.ADMIN || user.getRole() == User.Role.ANALYST;
    }

    /**
     * GET /api/transactions
     * List all transactions with optional filters.
     * Query params: type, category, startDate (YYYY-MM-DD), endDate (YYYY-MM-DD)
     * Access: ALL roles (VIEWER, ANALYST, ADMIN)
     */
    @GetMapping
    public ResponseEntity<?> getTransactions(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            HttpServletRequest request) {

        try {
            List<Transaction> transactions = transactionService
                    .getFilteredTransactions(type, category, startDate, endDate);
            return ResponseEntity.ok(transactions);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * GET /api/transactions/{id}
     * Get a single transaction by ID.
     * Access: ALL roles
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getTransactionById(@PathVariable Long id, HttpServletRequest request) {
        Optional<Transaction> transaction = transactionService.getTransactionById(id);
        return transaction.map(ResponseEntity::ok)
                          .orElse(ResponseEntity.notFound().build());
    }

    /**
     * POST /api/transactions
     * Create a new financial record.
     * Access: ADMIN only
     */
    @PostMapping
    public ResponseEntity<?> createTransaction(@Valid @RequestBody Transaction transaction,
                                                HttpServletRequest request) {
        User currentUser = getCurrentUser(request);

        if (!isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied. Only ADMIN can create transactions."));
        }

        try {
            Transaction created = transactionService.createTransaction(transaction, currentUser.getId());
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * PUT /api/transactions/{id}
     * Update an existing transaction.
     * Access: ADMIN only
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateTransaction(@PathVariable Long id,
                                                @RequestBody Transaction updatedData,
                                                HttpServletRequest request) {
        User currentUser = getCurrentUser(request);

        if (!isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied. Only ADMIN can update transactions."));
        }

        try {
            Transaction updated = transactionService.updateTransaction(id, updatedData);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * DELETE /api/transactions/{id}
     * Soft-delete a transaction.
     * Access: ADMIN only
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTransaction(@PathVariable Long id, HttpServletRequest request) {
        User currentUser = getCurrentUser(request);

        if (!isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied. Only ADMIN can delete transactions."));
        }

        try {
            transactionService.deleteTransaction(id);
            return ResponseEntity.ok(Map.of("message", "Transaction deleted successfully."));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }
}
