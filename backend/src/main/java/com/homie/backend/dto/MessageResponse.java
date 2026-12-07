package com.homie.backend.dto;
import lombok.AllArgsConstructor;
import lombok.Data;
@Data @AllArgsConstructor
public class MessageResponse { private String message; private Integer resendAfterSeconds; private String resetToken; }
