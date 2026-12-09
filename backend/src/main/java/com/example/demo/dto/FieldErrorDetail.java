package com.example.demo.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter

public class FieldErrorDetail {
    private String field;
    private String code;
    private String message;

    public FieldErrorDetail() {}

    public FieldErrorDetail(String field, String code, String message) {
        this.field = field;
        this.code = code;
        this.message = message;
    }
}