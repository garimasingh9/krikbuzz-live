package com.krikbuzz.live.ai;

import java.util.Optional;

public interface AiProvider {
    /** Returns empty on an unavailable, invalid or rate-limited provider response. */
    Optional<String> generate(String instruction, String input);
}
