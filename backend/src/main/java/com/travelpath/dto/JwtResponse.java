package com.travelpath.dto;

public class JwtResponse {
    private boolean success;
    private String token;
    private UserDto user;
    private String message;

    public JwtResponse() {
    }

    public JwtResponse(boolean success, String token, UserDto user, String message) {
        this.success = success;
        this.token = token;
        this.user = user;
        this.message = message;
    }

    public static JwtResponse success(String token, UserDto user) {
        return new JwtResponse(true, token, user, null);
    }

    public static JwtResponse failure(String message) {
        return new JwtResponse(false, null, null, message);
    }

    // Getter和Setter方法
    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public UserDto getUser() {
        return user;
    }

    public void setUser(UserDto user) {
        this.user = user;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}