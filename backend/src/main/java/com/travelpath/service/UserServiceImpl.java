package com.travelpath.service;

import com.travelpath.dto.JwtResponse;
import com.travelpath.dto.LoginRequest;
import com.travelpath.dto.RegisterRequest;
import com.travelpath.dto.UserDto;
import com.travelpath.model.User;
import com.travelpath.model.UserRole;
import com.travelpath.repository.UserRepository;
import com.travelpath.security.JwtTokenUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    @Override
    public JwtResponse register(RegisterRequest registerRequest) {
        // 检查邮箱是否已被注册
        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            return JwtResponse.failure("邮箱已被注册");
        }

        // 检查用户名是否已被使用
        if (userRepository.existsByUsername(registerRequest.getUsername())) {
            return JwtResponse.failure("用户名已被使用");
        }

        // 创建新用户
        User user = new User();
        user.setUsername(registerRequest.getUsername());
        user.setEmail(registerRequest.getEmail());
        user.setPassword(passwordEncoder.encode(registerRequest.getPassword()));
        user.setAvatarUrl(registerRequest.getAvatarUrl());
        user.setRegistrationDate(LocalDateTime.now());
        user.setRole(UserRole.USER);

        userRepository.save(user);

        // 自动登录
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(registerRequest.getEmail(), registerRequest.getPassword()));
        } catch (BadCredentialsException e) {
            // 理论上不应该到这里，因为我们刚刚创建了用户
            return JwtResponse.failure("自动登录失败，请尝试手动登录");
        }

        final UserDetails userDetails = org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password(user.getPassword())
                .authorities("ROLE_" + user.getRole().name())
                .build();

        final String token = jwtTokenUtil.generateToken(userDetails);

        UserDto userDto = convertToDto(user);
        return JwtResponse.success(token, userDto);
    }

    @Override
    public JwtResponse login(LoginRequest loginRequest) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginRequest.getEmail(), loginRequest.getPassword()));

            final UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            final String token = jwtTokenUtil.generateToken(userDetails);

            User user = userRepository.findByEmail(loginRequest.getEmail())
                    .orElseThrow(() -> new RuntimeException("用户不存在"));

            UserDto userDto = convertToDto(user);
            return JwtResponse.success(token, userDto);
        } catch (BadCredentialsException e) {
            return JwtResponse.failure("邮箱或密码错误");
        }
    }

    @Override
    public UserDto getUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        return convertToDto(user);
    }

    @Override
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    public boolean existsByUsername(String username) {
        return userRepository.existsByUsername(username);
    }

    private UserDto convertToDto(User user) {
        return new UserDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getAvatarUrl(),
                user.getRegistrationDate());
    }
}