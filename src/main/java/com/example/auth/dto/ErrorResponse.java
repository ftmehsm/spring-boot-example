package com.example.auth.dto;

public record ErrorResponse(
        int status,
        String message
) {}