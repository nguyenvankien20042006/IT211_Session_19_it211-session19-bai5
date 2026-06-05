package com.example.bai5.security.jwt;

import com.example.bai5.model.dto.response.JWTResponse;
import com.example.bai5.model.entity.RefreshToken;
import com.example.bai5.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private final JWTProvider jWTProvider;
    @Value("${jwt.refresh_expiration}")
    private Long expiration;
    private final RefreshTokenRepository refreshTokenRepository;

    public RefreshToken generateToken(String username) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        RefreshToken refreshToken = RefreshToken.builder().token(UUID.randomUUID().toString()).username(username).expiresAt(expiryDate).revoked(false).build();

        return refreshTokenRepository.save(refreshToken);
    }

    public RefreshToken findByToken(String token) {
        return refreshTokenRepository.findByToken(token).orElseThrow(() -> new RuntimeException("Invalid refresh token"));
    }

    public boolean verifyToken(String token) {
        RefreshToken refreshToken = findByToken(token);
        if (refreshToken.getRevoked()) {
            return false;
        }
        return refreshToken.getExpiresAt().after(new Date());
    }

    public RefreshToken revokeToken(String token) {
        RefreshToken refreshToken = findByToken(token);
        refreshToken.setRevoked(true);
        return refreshTokenRepository.save(refreshToken);
    }

    public JWTResponse refreshToken(String token) {
        if (!verifyToken(token)) {
            throw new RuntimeException("Invalid refresh token");
        }
        RefreshToken refreshToken = findByToken(token);
        String newToken = jWTProvider.generateToken(refreshToken.getUsername());
        return JWTResponse.builder().accessToken(newToken).refreshToken(token).build();
    }
}