package com.example.bai5.controller;

import com.example.bai5.model.dto.request.LoginRequest;
import com.example.bai5.model.dto.request.RefreshTokenRequest;
import com.example.bai5.model.dto.request.RegisterRequest;
import com.example.bai5.model.dto.response.ApiDataResponse;
import com.example.bai5.model.dto.response.JWTResponse;
import com.example.bai5.model.entity.User;
import com.example.bai5.security.jwt.RefreshTokenService;
import com.example.bai5.service.AuthService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@AllArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;

    @PostMapping("/register")
    public ResponseEntity<ApiDataResponse<User>> register(@RequestBody RegisterRequest request) {
        return new ResponseEntity<>(new ApiDataResponse<>(true, "User registered successfully", authService.register(request), HttpStatus.CREATED), HttpStatus.CREATED);
    }

    @PostMapping("/login")
    public ResponseEntity<JWTResponse> login(@RequestBody LoginRequest request) {
        return new ResponseEntity<>(authService.login(request), HttpStatus.OK);
    }

    @PostMapping("/refresh")
    public ResponseEntity<JWTResponse> refresh(@RequestBody RefreshTokenRequest request) {
        return new ResponseEntity<>(refreshTokenService.refreshToken(request.getToken()), HttpStatus.OK);
    }
}
