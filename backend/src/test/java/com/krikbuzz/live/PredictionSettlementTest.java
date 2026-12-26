package com.krikbuzz.live;
import com.krikbuzz.live.service.PredictionSettlementService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PredictionSettlementTest {
 @Test void scoresExactAdjacentAndNonAdjacentBuckets(){
  assertEquals(10,PredictionSettlementService.points("0-5",PredictionSettlementService.bucket(4)));
  assertEquals(3,PredictionSettlementService.points("6-10",PredictionSettlementService.bucket(4)));
  assertEquals(0,PredictionSettlementService.points("11+",PredictionSettlementService.bucket(4)));
  assertEquals(3,PredictionSettlementService.points("6-10",PredictionSettlementService.bucket(13)));
  assertEquals("6-10",PredictionSettlementService.bucket(10));
  assertThrows(IllegalArgumentException.class,()->PredictionSettlementService.bucket(-1));
 }
}
