package com.krikbuzz.live;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.service.PlayerEngine;
import com.krikbuzz.live.service.ScorecardService;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlayerScorecardTest {
    @Test void strikeWicketAndOverTransitionsAreDeterministic() {
        var match=new Match("demo"); var first=new Ball();first.legal=true;first.runs=1;
        PlayerEngine.attribute(match,first,null); assertEquals("Arin Shah",first.strikerName); assertEquals("Kabir Sen",first.nonStrikerName);
        match.legalBalls=1;var next=new Ball();next.legal=true;PlayerEngine.attribute(match,next,first);
        assertEquals("Kabir Sen",next.strikerName);assertEquals("Arin Shah",next.nonStrikerName);
        next.wicket=true;match.wickets=1;match.legalBalls=2;var replacement=new Ball();replacement.legal=true;PlayerEngine.attribute(match,replacement,next);
        assertEquals("Dev Rao",replacement.strikerName);
        replacement.runs=0;replacement.batterRuns=0;match.legalBalls=6;var newOver=new Ball();newOver.over=1;newOver.legal=true;PlayerEngine.attribute(match,newOver,replacement);
        assertEquals("Arin Shah",newOver.strikerName);assertNotEquals(first.bowlerName,newOver.bowlerName);
        assertEquals(PlayerEngine.roll("demo",2,1,4),PlayerEngine.roll("demo",2,1,4));
    }
    @Test void scorecardCalculatesOnlyAttributedBallsAndIncludesExtras() {
        var old=new Ball();old.innings=1;old.runs=4;old.legal=true;
        var four=new Ball();four.innings=1;four.strikerName="A";four.nonStrikerName="B";four.bowlerName="C";four.runs=4;four.batterRuns=4;four.legal=true;
        var extra=new Ball();extra.innings=1;extra.strikerName="A";extra.nonStrikerName="B";extra.bowlerName="C";extra.runs=1;extra.batterRuns=0;extra.legal=false;
        var wicket=new Ball();wicket.innings=1;wicket.strikerName="A";wicket.nonStrikerName="B";wicket.bowlerName="C";wicket.runs=0;wicket.batterRuns=0;wicket.legal=true;wicket.wicket=true;
        var card=ScorecardService.calculate("demo",1,1,List.of(old,four,extra,wicket));
        assertEquals(1,card.unattributedDeliveries()); assertEquals(4,card.batting().get(0).runs()); assertEquals(2,card.batting().get(0).balls());
        assertEquals(200.0,card.batting().get(0).strikeRate());assertTrue(card.batting().get(0).dismissed());
        assertEquals(5,card.bowling().get(0).runs());assertEquals(2,card.bowling().get(0).legalBalls());assertEquals(1,card.bowling().get(0).wickets());
    }
    @Test void legacyInningsDoesNotAcquireInventedPlayerIdentity() {
        var match=new Match("demo");match.legalBalls=3;
        var old=new Ball();var next=new Ball();PlayerEngine.attribute(match,next,old);
        assertNull(next.strikerName);assertNull(next.batterRuns);
    }
}
