package com.example.demo.exception;

public class FeeConfigUnchangedException extends RuntimeException {
    public FeeConfigUnchangedException(String message) { super(message); }
}