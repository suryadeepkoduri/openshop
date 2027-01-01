package com.suryadeep.openshop.controller.admin;

import com.suryadeep.openshop.dto.response.AdminStatsResponse;
import com.suryadeep.openshop.service.AdminStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@AllArgsConstructor
@RestController
@RequestMapping("/api/admin/stats")
@Tag(name = "Admin - Dashboard", description = "Store statistics for administrators")
@SecurityRequirement(name = "bearerAuth")
public class AdminDashboardController {

    private final AdminStatsService adminStatsService;

    @Operation(summary = "Get store statistics", description = "Returns product, category, order counts and total revenue (Admin only)")
    @GetMapping("")
    public ResponseEntity<AdminStatsResponse> getStats() {
        log.info("Fetching admin dashboard statistics");
        return ResponseEntity.ok(adminStatsService.getStats());
    }
}
