package com.homie.backend.controller;
import com.homie.backend.dto.AdminRequests.ReportRequest;
import com.homie.backend.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/reports") @RequiredArgsConstructor
public class ReportController {
    private final AdminService admin;
    @PostMapping public AdminService.ReportView report(@Valid @RequestBody ReportRequest req, Authentication auth) { return admin.submitReport(auth.getName(),req.targetType(),req.targetId(),req.reason(),req.details()); }
}
