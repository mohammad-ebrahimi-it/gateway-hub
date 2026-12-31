package ir.gatewayhub.identity.token;

public record AccessToken(String value, long expiresInSecond) {
    @Override
    public String toString() {
        return "AccessToken[***]";
    }
}
