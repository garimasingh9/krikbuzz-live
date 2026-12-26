package com.krikbuzz.live;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.ai.GeminiAiProvider;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class GeminiAiProviderTest {
 @Test void disabledOrInvalidConfigurationFallsBackWithoutNetwork(){
  assertTrue(new GeminiAiProvider(new ObjectMapper(),"none","example","key",true).generate("instruction","data").isEmpty());
  assertTrue(new GeminiAiProvider(new ObjectMapper(),"gemini","../invalid","key",true).generate("instruction","data").isEmpty());
  assertTrue(new GeminiAiProvider(new ObjectMapper(),"gemini","example","",true).generate("instruction","data").isEmpty());
  assertTrue(new GeminiAiProvider(new ObjectMapper(),"gemini","example","key",false).generate("instruction","data").isEmpty());
 }
}
