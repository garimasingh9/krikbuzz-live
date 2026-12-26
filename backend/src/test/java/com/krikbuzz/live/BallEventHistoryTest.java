package com.krikbuzz.live;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.service.BallEventHistory;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class BallEventHistoryTest {
    private Ball ball(long seq, int cycle, int innings, int runs, boolean legal, boolean wicket) {
        Ball b = new Ball(); b.matchId="demo"; b.seq=seq; b.matchCycle=cycle; b.innings=innings;
        b.runs=runs; b.legal=legal; b.wicket=wicket; b.commentary="delivery"; return b;
    }
    @Test void reconstructsEachScoreIncludingExtrasWicketsAndCycleChanges() {
        var log=List.of(ball(1,1,1,4,true,false),ball(2,1,1,1,false,false),
                ball(3,1,1,0,true,true),ball(4,1,2,2,true,false),ball(5,2,1,6,true,false));
        var events=BallEventHistory.reconstruct(log,1);
        assertEquals(List.of(2L,3L,4L,5L),events.stream().map(e->e.get("seq")).toList());
        assertEquals(Map.of("runs",5,"wickets",0,"legalBalls",1,"overs","0.1","runRate",30.0),events.get(0).get("score"));
        assertEquals(Map.of("runs",5,"wickets",1,"legalBalls",2,"overs","0.2","runRate",15.0),events.get(1).get("score"));
        assertEquals(Map.of("runs",2,"wickets",0,"legalBalls",1,"overs","0.1","runRate",12.0),events.get(2).get("score"));
        assertEquals(Map.of("runs",6,"wickets",0,"legalBalls",1,"overs","0.1","runRate",36.0),events.get(3).get("score"));
    }
}
