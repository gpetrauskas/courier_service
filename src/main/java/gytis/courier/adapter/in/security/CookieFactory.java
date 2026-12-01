package gytis.courier.adapter.in.security;

import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CookieFactory {
    public static final String JWT = "jwt";
    public static final String REFRESH = "refresh";
    public static final String CSRF = "XSRF-TOKEN";
    public final boolean secureCookie;

    CookieFactory(@Value("${cookies.secure}") boolean isSecure) {
        this.secureCookie = isSecure;
    }

    public Cookie build(String name, String value, int maxAge, boolean httpOnly) {
        Cookie cookie = new Cookie(name, value);
        cookie.setPath("/");
        cookie.setAttribute("SameSite", "Strict");
        cookie.setMaxAge(maxAge);
        cookie.setHttpOnly(httpOnly);
        cookie.setSecure(secureCookie);

        return cookie;
    }

    public Cookie createAuthCookie(String name, String token, int maxAge) {
        return build(name, token, maxAge, true);
    }

    public Cookie createCsrfCookie(int maxAge) {
        return build(CSRF, UUID.randomUUID().toString(), maxAge, false);
    }
}
