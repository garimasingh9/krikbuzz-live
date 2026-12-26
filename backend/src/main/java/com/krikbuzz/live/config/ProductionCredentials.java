package com.krikbuzz.live.config;

import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Fail startup rather than silently using local-development credentials in production. */
@Component
@Profile("prod")
public class ProductionCredentials {
    public ProductionCredentials(@Value("${krikbuzz.jwt-secret}") String jwt,
                                 @Value("${spring.datasource.password:}") String databasePassword,
                                 @Value("${krikbuzz.cors-origins}") String origins) {
        validate(jwt, databasePassword, origins);
    }
    static void validate(String jwt, String databasePassword, String origins) {
        if (jwt == null || jwt.getBytes(StandardCharsets.UTF_8).length < 32 || placeholder(jwt))
            throw new IllegalStateException("Production JWT_SECRET must be a non-placeholder secret of at least 32 bytes");
        if (databasePassword == null || databasePassword.length() < 16 || placeholder(databasePassword))
            throw new IllegalStateException("Production database password must be non-placeholder and at least 16 characters");
        for (String origin : WebConfig.origins(origins)) {
            try {
                URI uri=URI.create(origin); String host=uri.getHost(); String scheme=uri.getScheme();
                boolean loopback="localhost".equalsIgnoreCase(host)||"127.0.0.1".equals(host)||"[::1]".equals(host)||"::1".equals(host);
                if (host==null || uri.getUserInfo()!=null || uri.getQuery()!=null || uri.getFragment()!=null ||
                    (uri.getPath()!=null && !uri.getPath().isEmpty()) || uri.getPort()>65535 ||
                    !("https".equalsIgnoreCase(scheme) || (loopback && "http".equalsIgnoreCase(scheme)))) throw new IllegalArgumentException();
            } catch (IllegalArgumentException ex) { throw new IllegalStateException("Production CORS origins must be explicit HTTPS origins (HTTP is allowed only for localhost)"); }
        }
    }
    private static boolean placeholder(String value) {
        String lower=value.toLowerCase(Locale.ROOT).trim();
        return lower.contains("development") || lower.contains("replace") || lower.contains("change-me") ||
                lower.contains("example") || lower.contains("local-test") || lower.equals("password") ||
                lower.equals("postgres") || lower.equals("krikbuzz") || lower.chars().distinct().count() < 6;
    }
}
