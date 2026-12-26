package com.krikbuzz.live.config;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProductionCredentialsTest {
    @Test void rejectsKnownDefaultsAndMissingValues() {
        String jwt="distinct-jwt-value-with-more-than-32-characters", db="distinct-long-db-value";
        assertThrows(IllegalStateException.class, () -> ProductionCredentials.validate("development-only-secret-must-be-at-least-32-characters", db, "https://example.org"));
        assertThrows(IllegalStateException.class, () -> ProductionCredentials.validate(jwt, "krikbuzz", "https://example.org"));
        assertThrows(IllegalStateException.class, () -> ProductionCredentials.validate(jwt, "", "https://example.org"));
        assertThrows(IllegalStateException.class, () -> ProductionCredentials.validate(jwt, db, "http://public.example"));
        assertThrows(IllegalStateException.class, () -> ProductionCredentials.validate(jwt, db, "https://example.org/path"));
        assertDoesNotThrow(() -> ProductionCredentials.validate(jwt, db, "https://example.org,http://localhost:5173"));
    }
}
