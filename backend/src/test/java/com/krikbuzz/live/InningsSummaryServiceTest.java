package com.krikbuzz.live;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.service.InningsSummaryService;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InningsSummaryServiceTest {
    @Test void calculatesOnlyFromRecordedDeliveriesIncludingExtrasAndSeparateInnings() {
        var four = delivery(1, 4, true, false); var extra = delivery(1, 1, false, false);
        var wicket = delivery(1, 0, true, true); var six = delivery(2, 6, true, false);
        var summary = InningsSummaryService.summarize(List.of(four, extra, wicket, six));
        assertEquals(2, summary.size());
        var first = summary.get(0);
        assertEquals(5, first.runs()); assertEquals(1, first.wickets()); assertEquals(2, first.legalBalls());
        assertEquals("0.2", first.overs()); assertEquals(3, first.deliveries()); assertEquals(1, first.fourRunDeliveries());
        assertEquals(6, summary.get(1).runs()); assertEquals(1, summary.get(1).sixRunDeliveries());
    }
    private Ball delivery(int innings, int runs, boolean legal, boolean wicket) {
        var ball = new Ball(); ball.innings=innings; ball.runs=runs; ball.legal=legal; ball.wicket=wicket; return ball;
    }
}
