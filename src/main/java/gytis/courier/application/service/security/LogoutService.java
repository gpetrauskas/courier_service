package gytis.courier.application.service.security;

import gytis.courier.application.port.in.security.LogoutUseCase;
import gytis.courier.application.port.out.auth.RefreshTokenCommandPort;
import gytis.courier.application.port.out.auth.TokenValidatorPort;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class LogoutService implements LogoutUseCase {
    private final TokenValidatorPort validatorPort;
    private final RefreshTokenCommandPort refreshPort;
    private final Clock clock;

    public LogoutService(TokenValidatorPort validatorPort, RefreshTokenCommandPort refreshPort, Clock clock) {
        this.validatorPort = validatorPort;
        this.refreshPort = refreshPort;
        this.clock = clock;
    }

    @Override
    public void revokeJti(String refreshToken) {
        var result = validatorPort.validateRefreshToken(refreshToken);
        refreshPort.revokeByJti(result.jti(), LocalDateTime.now(clock));
    }
}
