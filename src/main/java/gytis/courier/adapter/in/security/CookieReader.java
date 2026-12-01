package gytis.courier.adapter.in.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;

public class CookieReader {
    public static String getToken(HttpServletRequest request, String tokenName) {
        if (request.getCookies() == null) return null;

        return Arrays.stream(request.getCookies())
                .filter(t -> t.getName().equals(tokenName))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }
}
