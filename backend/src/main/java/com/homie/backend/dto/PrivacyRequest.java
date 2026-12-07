package com.homie.backend.dto;

import jakarta.validation.constraints.NotNull;

public record PrivacyRequest(@NotNull Boolean privateAccount) { }
