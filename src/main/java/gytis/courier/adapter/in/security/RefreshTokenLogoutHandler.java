package gytis.courier.adapter.in.security;

import gytis.courier.application.port.in.security.LogoutUseCase;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

@Component
public class RefreshTokenLogoutHandler implements LogoutHandler {
    private final LogoutUseCase logout;
    private final Logger logger = LoggerFactory.getLogger(RefreshTokenLogoutHandler.class);

    public RefreshTokenLogoutHandler(LogoutUseCase logout) {
        this.logout = logout;
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        System.out.println("as cia ?");

        String refresh = CookieReader.getToken(request, "refresh");
        if (refresh == null || refresh.isBlank()) return;

        try {
            logout.revokeJti(refresh);
        } catch (Exception e) {
            logger.warn("Revoking refresh token failed", e);
        }
    }
}
