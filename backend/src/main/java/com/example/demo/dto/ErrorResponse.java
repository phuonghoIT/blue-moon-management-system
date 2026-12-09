package com.example.demo.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter

public class ErrorResponse {
    private String error;
    private String message;
    private String timestamp;
    private List<FieldErrorDetail> details;

    public ErrorResponse() {}

    public ErrorResponse(String error, String message, String timestamp, List<FieldErrorDetail> details) {
        this.error = error;
        this.message = message;
        this.timestamp = timestamp;
        this.details = details;
    }
}