package com.krikbuzz.live.ai;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AiCommentaryWorkerTest {
 @Test void allowedPhrasesUseOnlyRecordedFacts(){
  assertEquals("Wicket!",AiCommentaryWorker.allowedPhrase(0,true,true));
  assertEquals("An extra is added.",AiCommentaryWorker.allowedPhrase(1,false,false));
  assertEquals("Four runs.",AiCommentaryWorker.allowedPhrase(4,false,true));
  assertEquals("A dot ball.",AiCommentaryWorker.allowedPhrase(0,false,true));
 }
}
