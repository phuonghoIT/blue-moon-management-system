package com.example.demo.dto;

import java.util.List;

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

    public String getError() { return error; }
    public void setError(String error) { this.error = error; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    public List<FieldErrorDetail> getDetails() { return details; }
    public void setDetails(List<FieldErrorDetail> details) { this.details = details; }
}