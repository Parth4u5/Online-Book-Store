package com.bookstore.dto;

/** Structured JSON error body returned by every REST endpoint. */
public class ApiError {

    private int status;
    private String message;

    public ApiError() {
    }

    public ApiError(int status, String message) {
        this.status = status;
        this.message = message;
    }

    public static ApiError of(int status, String message) {
        return new ApiError(status, message);
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
