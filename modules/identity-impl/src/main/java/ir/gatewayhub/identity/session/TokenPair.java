package ir.gatewayhub.identity.session;

import ir.gatewayhub.identity.token.AccessToken;

import java.time.Instant;

public record TokenPair(AccessToken accessToken, String refreshToken, Instant refreshTokenExpiresAt) {
    @Override
    public String toString() {
        return "TokenPair[***]";
    }
}
