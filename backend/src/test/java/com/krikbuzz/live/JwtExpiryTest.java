package com.krikbuzz.live;

import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.security.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JwtExpiryTest {
    @Test void expiredTokensAreRejectedAndCurrentTokensResolveTheSubject() {
        String testSecret="isolated-test-signing-secret-with-at-least-32-bytes";
        var user=new User("test-user","Test Fan","fan@example.test","not-a-real-password-hash","FAN");
        var expired=new JwtService(testSecret,-1);
        var current=new JwtService(testSecret,10);
        assertThrows(ExpiredJwtException.class,()->expired.subject(expired.create(user)));
        assertEquals("test-user",current.subject(current.create(user)));
    }
}
