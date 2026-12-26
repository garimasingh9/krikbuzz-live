package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.repository.BallRepository;
import org.springframework.stereotype.Service;
import java.util.*;

/** Reconstructs post-delivery totals from the stored delivery log. */
@Service
public class BallEventHistory {
    private final BallRepository balls;
    public BallEventHistory(BallRepository balls) { this.balls = balls; }

    public List<Map<String,Object>> after(String matchId, long since) {
        return convert(balls.replay(matchId, since));
    }

    public List<Map<String,Object>> page(String matchId, long since, long highWater) {
        return convert(balls.page(matchId, since, highWater, org.springframework.data.domain.PageRequest.of(0, 128)));
    }

    private List<Map<String,Object>> convert(List<Ball> records) {
        List<Map<String,Object>> result = new ArrayList<>();
        for (Ball b : records) {
            if (b.scoreRuns == null || b.scoreWickets == null || b.scoreLegalBalls == null)
                throw new IllegalStateException("Ball score snapshot is missing for sequence " + b.seq);
            result.add(event(b, b.scoreRuns, b.scoreWickets, b.scoreLegalBalls));
        }
        return result;
    }

    public static List<Map<String,Object>> reconstruct(List<Ball> ordered, long since) {
        List<Map<String,Object>> events = new ArrayList<>();
        int runs = 0, wickets = 0, legal = 0, cycle = -1, innings = -1;
        for (Ball b : ordered) {
            if (b.matchCycle != cycle || b.innings != innings) {
                runs = 0; wickets = 0; legal = 0; cycle = b.matchCycle; innings = b.innings;
            }
            runs += b.runs;
            if (b.wicket) wickets++;
            if (b.legal) legal++;
            if (b.seq <= since) continue;
            events.add(event(b,runs,wickets,legal));
        }
        return events;
    }

    private static Map<String,Object> event(Ball b, int runs, int wickets, int legal) {
            Map<String,Object> event = new LinkedHashMap<>();
            event.put("type", "ball"); event.put("matchId", b.matchId); event.put("seq", b.seq);
            event.put("matchCycle", b.matchCycle); event.put("innings", b.innings); event.put("over", b.over);
            event.put("ballNumber", b.ballNumber); event.put("runs", b.runs); event.put("isWicket", b.wicket);
            event.put("isLegalDelivery", b.legal); event.put("commentary", b.commentary); event.put("commentarySource", b.commentarySource);
            event.put("timestamp", b.createdAt.toString());
            event.put("striker",b.strikerName); event.put("nonStriker",b.nonStrikerName); event.put("bowler",b.bowlerName); event.put("batterRuns",b.batterRuns);
            event.put("score", Map.of("runs", runs, "wickets", wickets, "legalBalls", legal,
                    "overs", MatchService.overs(legal), "runRate", MatchService.rr(runs, legal)));
            return event;
    }
}
