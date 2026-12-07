package com.homie.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AdminRequests {
    private AdminRequests() {}
    public record ReasonRequest(@NotBlank @Size(max=1000) String reason) {}
    public record ReportRequest(@NotBlank String targetType, @NotNull Long targetId, @NotBlank String reason, @Size(max=1000) String details) {}
    public record ReportDecisionRequest(@NotBlank @Size(max=1000) String decision) {}
}
