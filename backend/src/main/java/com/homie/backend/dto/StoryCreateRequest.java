package com.homie.backend.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record StoryCreateRequest(@NotBlank @Size(max = 16_000_000) String image) {}
