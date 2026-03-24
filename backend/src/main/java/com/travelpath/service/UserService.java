package com.travelpath.service;

import com.travelpath.dto.RegisterRequest;
import com.travelpath.dto.LoginRequest;
import com.travelpath.dto.UserDto;
import com.travelpath.dto.JwtResponse;

public interface UserService {
    JwtResponse register(RegisterRequest registerRequest);

    JwtResponse login(LoginRequest loginRequest);

    UserDto getUserByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);
}