package com.finance.controller;

import com.finance.middleware.AccessControlFilter;
import com.finance.model.User;
import com.finance.service.TransactionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final TransactionService transactionService;

    public DashboardController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    private User getCurrentUser(HttpServletRequest request) {
        return (User) request.getAttribute(AccessControlFilter.CURRENT_USER_ATTR);
    }

    private boolean isAnalystOrAbove(User user) {
        return user.getRole() == User.Role.ADMIN || user.getRole() == User.Role.ANALYST;
    }

    /**
     * GET /api/dashboard/summary
     * Returns total income, total expense, net balance, recent activity.
     * Access: ANALYST and ADMIN
     */
    @GetMapping("/summary")
    public ResponseEntity<?> getDashboardSummary(HttpServletRequest request) {
        User currentUser = getCurrentUser(request);

        if (!isAnalystOrAbove(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied. Only ANALYST and ADMIN can access dashboard summary."));
        }

        return ResponseEntity.ok(transactionService.getDashboardSummary());
    }

    /**
     * GET /api/dashboard/category-totals
     * Returns spending and income totals grouped by category.
     * Access: ANALYST and ADMIN
     */
    @GetMapping("/category-totals")
    public ResponseEntity<?> getCategoryWiseTotals(HttpServletRequest request) {
        User currentUser = getCurrentUser(request);

        if (!isAnalystOrAbove(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied. Only ANALYST and ADMIN can access category totals."));
        }

        return ResponseEntity.ok(transactionService.getCategoryWiseTotals());
    }

    /**
     * GET /api/dashboard/monthly-trends
     * Returns monthly income and expense trends.
     * Access: ANALYST and ADMIN
     */
    @GetMapping("/monthly-trends")
    public ResponseEntity<?> getMonthlyTrends(HttpServletRequest request) {
        User currentUser = getCurrentUser(request);

        if (!isAnalystOrAbove(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied. Only ANALYST and ADMIN can access monthly trends."));
        }

        return ResponseEntity.ok(transactionService.getMonthlyTrends());
    }

    /**
     * GET /api/dashboard/recent-activity
     * Returns last 5 transactions.
     * Access: ALL roles
     */
    @GetMapping("/recent-activity")
    public ResponseEntity<?> getRecentActivity(HttpServletRequest request) {
        return ResponseEntity.ok(transactionService.getRecentActivity());
    }
}
