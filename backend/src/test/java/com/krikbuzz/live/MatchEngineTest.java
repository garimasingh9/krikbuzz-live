package com.krikbuzz.live; import com.krikbuzz.live.service.MatchService; import org.junit.jupiter.api.*; import static org.junit.jupiter.api.Assertions.*;
class MatchEngineTest {@Test void oversAreCricketNotation(){assertEquals("1.1",MatchService.overs(7));assertEquals(0.0,MatchService.rr(0,0));assertEquals(6.0,MatchService.rr(6,6));assertEquals(10.74,MatchService.rr(68,38));}}
