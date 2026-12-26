package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.repository.BallRepository;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScorecardService {
    public record Batting(String name,int runs,int balls,int fours,int sixes,double strikeRate,boolean dismissed) {}
    public record Bowling(String name,int legalBalls,String overs,int runs,int wickets,double economy) {}
    public record Scorecard(String matchId,int matchCycle,int innings,int recordedDeliveries,int unattributedDeliveries,
                            List<Batting> batting,List<Bowling> bowling,String currentStriker,String nonStriker,String currentBowler) {}
    private static final class Bat { int runs,balls,fours,sixes; boolean dismissed; }
    private static final class Bowl { int legal,runs,wickets; }
    private final MatchService matches; private final BallRepository balls;
    public ScorecardService(MatchService matches,BallRepository balls){this.matches=matches;this.balls=balls;}
    @Transactional(readOnly=true) public Scorecard current(String id,int innings){
        var match=matches.get(id); if(innings<1||innings>2)throw new IllegalArgumentException("Invalid innings");
        var records=balls.findByMatchIdAndMatchCycleOrderBySeqAsc(id,match.matchCycle);
        var card=calculate(id,match.matchCycle,innings,records);
        if(innings!=match.currentInnings)return card;
        var previous=records.stream().filter(b->b.innings==innings).reduce((a,b)->b).orElse(null);
        var next=new Ball();next.over=match.legalBalls/6;next.legal=true;PlayerEngine.attribute(match,next,previous);
        return new Scorecard(id,match.matchCycle,innings,card.recordedDeliveries(),card.unattributedDeliveries(),card.batting(),card.bowling(),next.strikerName,next.nonStrikerName,next.bowlerName);
    }
    public static Scorecard calculate(String id,int cycle,int innings,List<Ball> records){
        var batters=new LinkedHashMap<String,Bat>();var bowlers=new LinkedHashMap<String,Bowl>();int count=0,missing=0;
        for(var b:records){
            if(b.innings!=innings)continue;count++;
            if(b.strikerName==null||b.nonStrikerName==null||b.bowlerName==null||b.batterRuns==null){missing++;continue;}
            var batter=batters.computeIfAbsent(b.strikerName,k->new Bat());batters.computeIfAbsent(b.nonStrikerName,k->new Bat());
            batter.runs+=b.batterRuns;if(b.legal)batter.balls++;if(b.batterRuns==4)batter.fours++;if(b.batterRuns==6)batter.sixes++;if(b.wicket)batter.dismissed=true;
            var bowler=bowlers.computeIfAbsent(b.bowlerName,k->new Bowl());if(b.legal)bowler.legal++;bowler.runs+=b.runs;if(b.wicket)bowler.wickets++;
        }
        var batting=batters.entrySet().stream().map(e->{var b=e.getValue();return new Batting(e.getKey(),b.runs,b.balls,b.fours,b.sixes,b.balls==0?0:Math.round(b.runs*10000.0/b.balls)/100.0,b.dismissed);}).toList();
        var bowling=bowlers.entrySet().stream().map(e->{var b=e.getValue();return new Bowling(e.getKey(),b.legal,MatchService.overs(b.legal),b.runs,b.wickets,MatchService.rr(b.runs,b.legal));}).toList();
        return new Scorecard(id,cycle,innings,count,missing,batting,bowling,null,null,null);
    }
}
