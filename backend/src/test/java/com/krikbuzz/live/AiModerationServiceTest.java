package com.krikbuzz.live;
import com.krikbuzz.live.ai.*;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
class AiModerationServiceTest {
 @Test void allowsOnlyExplicitSafeAndFailsClosedOnProviderFailure(){
  new AiModerationService((i,v)->Optional.of("SAFE"),true).verify("Good shot");
  assertThrows(IllegalArgumentException.class,()->new AiModerationService((i,v)->Optional.of("BLOCK"),true).verify("abuse"));
  assertThrows(AiModerationService.ModerationUnavailableException.class,()->new AiModerationService((i,v)->Optional.empty(),true).verify("uncertain"));
  assertThrows(AiModerationService.ModerationUnavailableException.class,()->new AiModerationService((i,v)->Optional.of("SAFE with explanation"),true).verify("uncertain"));
 }
}
