package com.homie.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class FollowResponse {

    private Long followerId;
    private Long followingId;
}