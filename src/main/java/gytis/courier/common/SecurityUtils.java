package gytis.courier.common;

import gytis.courier.adapter.in.security.AuthenticatedPerson;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class SecurityUtils {
    public static String getCurrentPersonEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (!(auth instanceof UsernamePasswordAuthenticationToken token)) {
            return "SYSTEM";
        }

        if (!(token.getPrincipal() instanceof AuthenticatedPerson ap)) {
            return "SYSTEM";
        }

        return ap.email();
    }
}
