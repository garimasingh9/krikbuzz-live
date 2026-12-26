package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.repository.BallRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InningsSummaryService {
    public record InningsSummary(int innings, int runs, int wickets, int legalBalls, String overs,
                                 long deliveries, long fourRunDeliveries, long sixRunDeliveries) {}
    public record MatchSummary(String matchId, int matchCycle, List<InningsSummary> innings) {}
    private final MatchService matches;
    private final BallRepository balls;

    public InningsSummaryService(MatchService matches, BallRepository balls) { this.matches = matches; this.balls = balls; }

    @Transactional(readOnly = true)
    public MatchSummary summary(String matchId) {
        var match = matches.get(matchId);
        return new MatchSummary(matchId, match.matchCycle, summarize(balls.findByMatchIdAndMatchCycleOrderBySeqAsc(matchId, match.matchCycle)));
    }

    public static List<InningsSummary> summarize(List<Ball> recordedBalls) {
        var byInnings = new LinkedHashMap<Integer, List<Ball>>();
        for (var ball : recordedBalls)
            byInnings.computeIfAbsent(ball.innings, ignored -> new ArrayList<>()).add(ball);
        var summaries = byInnings.entrySet().stream().map(entry -> {
            var deliveries = entry.getValue();
            int runs = deliveries.stream().mapToInt(b -> b.runs).sum();
            int wickets = (int) deliveries.stream().filter(b -> b.wicket).count();
            int legal = (int) deliveries.stream().filter(b -> b.legal).count();
            return new InningsSummary(entry.getKey(), runs, wickets, legal, MatchService.overs(legal), deliveries.size(),
                    deliveries.stream().filter(b -> b.runs == 4).count(), deliveries.stream().filter(b -> b.runs == 6).count());
        }).toList();
        return summaries;
    }
}
