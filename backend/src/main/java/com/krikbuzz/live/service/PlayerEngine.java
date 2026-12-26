package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.Match;
import java.util.List;

/** Fictional rosters and deterministic strike/bowler rotation for recorded new innings. */
public final class PlayerEngine {
    private static final List<String> HAWKS = List.of("Arin Shah","Kabir Sen","Dev Rao","Nikhil Basu","Rohan Malik","Ishaan Vyas","Samir Das","Aman Mehta","Vikram Joshi","Neel Sethi","Taran Gill");
    private static final List<String> METEORS = List.of("Ravi Nair","Adil Khan","Kiran Roy","Milan Patel","Zayan Ali","Farhan Aziz","Omar Qureshi","Sahil Verma","Pranav Dey","Harsh Kapoor","Yash Anand");
    private PlayerEngine() {}

    public static void attribute(Match match, Ball ball, Ball previous) {
        var batters = match.currentInnings == 1 ? HAWKS : METEORS;
        var bowlers = match.currentInnings == 1 ? METEORS : HAWKS;
        if (previous == null) {
            if (match.legalBalls != 0 || match.wickets != 0) return;
            ball.strikerName=batters.get(0); ball.nonStrikerName=batters.get(1);
        } else {
            if (previous.strikerName == null || previous.nonStrikerName == null) return;
            ball.strikerName=previous.strikerName; ball.nonStrikerName=previous.nonStrikerName;
            if (previous.wicket) {
                if (match.wickets >= 10) return;
                ball.strikerName=batters.get(match.wickets + 1);
            } else if (previous.legal && previous.batterRuns != null && previous.batterRuns % 2 == 1) {
                swap(ball);
            }
            if (previous.legal && match.legalBalls % 6 == 0) swap(ball);
        }
        ball.bowlerName=bowlers.get(6 + (ball.over % 5));
        ball.batterRuns=ball.legal ? ball.runs : 0;
    }
    private static void swap(Ball ball) { String striker=ball.strikerName; ball.strikerName=ball.nonStrikerName; ball.nonStrikerName=striker; }
    public static int roll(String matchId, int cycle, int innings, long seq) {
        long value = seq + 0x9E3779B97F4A7C15L * (1L + cycle * 3L + innings) + matchId.hashCode();
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return (int) Math.floorMod(value ^ (value >>> 31),100L);
    }
}
