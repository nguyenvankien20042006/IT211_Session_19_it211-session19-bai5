package com.example.bai5.service;

import com.example.bai5.model.dto.request.LoginRequest;
import com.example.bai5.model.dto.request.RegisterRequest;
import com.example.bai5.model.dto.response.JWTResponse;
import com.example.bai5.model.entity.RefreshToken;
import com.example.bai5.model.entity.User;
import com.example.bai5.repository.UserRepository;
import com.example.bai5.security.jwt.JWTProvider;
import com.example.bai5.security.jwt.RefreshTokenService;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final JWTProvider jWTProvider;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;

    public User register(RegisterRequest request) {
        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new RuntimeException("User already exists");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEnabled(true);
        return userRepository.save(user);
    }

    public JWTResponse login(LoginRequest request) {
        UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                request.getUsername(),
                request.getPassword()
        );
        authenticationManager.authenticate(authenticationToken);

        String accessToken = jWTProvider.generateToken(request.getUsername());
        RefreshToken refreshToken = refreshTokenService.generateToken(request.getUsername());
        return new JWTResponse(accessToken, refreshToken.getToken());
    }
}
