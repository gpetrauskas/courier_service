package gytis.courier.application.port.in.security;

public interface LogoutUseCase {
    void revokeJti(String refreshToken);
}
