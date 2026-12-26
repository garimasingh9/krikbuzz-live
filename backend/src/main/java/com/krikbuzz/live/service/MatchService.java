package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.event.OutboxService;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.MatchRepository;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;

@Service
public class MatchService {
    final MatchRepository matches; final BallRepository balls; final OutboxService outbox; final PredictionSettlementService settlements;
    public MatchService(MatchRepository matches, BallRepository balls, OutboxService outbox, PredictionSettlementService settlements) { this.matches=matches;this.balls=balls;this.outbox=outbox;this.settlements=settlements; }
    public void ensureDemo(){if(!matches.existsById("demo"))matches.save(new Match("demo"));}
    public List<Match> all(){return matches.findAll();}
    public Match get(String id){return matches.findById(id).orElseThrow(()->new NoSuchElementException("Match not found"));}
    public List<Ball> replay(String id,long since){get(id);return balls.replay(id,since);}
    @Transactional public void delivery(String id){
        var m=matches.findForUpdate(id).orElseThrow(()->new NoSuchElementException("Match not found"));
        if(!"LIVE".equals(m.status))return;
        var previous=balls.findTopByMatchIdAndMatchCycleAndInningsOrderBySeqDesc(id,m.matchCycle,m.currentInnings).orElse(null);
        var b=new Ball(); b.matchId=id;b.seq=m.currentSequence+1;b.matchCycle=m.matchCycle;b.innings=m.currentInnings;b.over=m.legalBalls/6;b.ballNumber=m.legalBalls%6+1;
        int roll=PlayerEngine.roll(id,m.matchCycle,m.currentInnings,b.seq);
        b.legal=roll>=10;b.wicket=roll>=94;b.runs=b.wicket?0:roll<10?1:roll<30?0:roll<62?1:roll<78?2:roll<84?3:roll<93?4:6;
        PlayerEngine.attribute(m,b,previous); b.commentary=commentary(b);
        m.currentSequence=b.seq;m.totalRuns+=b.runs;if(b.legal)m.legalBalls++;if(b.wicket)m.wickets++;m.updatedAt=Instant.now();
        boolean finished=m.legalBalls>=120||m.wickets>=10||(m.currentInnings==2&&m.target!=null&&m.totalRuns>=m.target);
        matches.save(m);balls.saveAndFlush(b);outbox.enqueueBall(b,m);
        if((b.legal&&m.legalBalls%6==0)||finished)settlements.settle(id,b.matchCycle,b.innings,b.over);
        if(finished) {
            if(m.currentInnings==1) { m.target=m.totalRuns+1; m.currentInnings=2; m.totalRuns=0; m.wickets=0; m.legalBalls=0; }
            else { m.matchCycle++;m.currentInnings=1;m.target=null;m.totalRuns=0;m.wickets=0;m.legalBalls=0; }
            m.updatedAt=Instant.now();matches.save(m);
        }
    }
    public static String overs(int legal){return (legal/6)+"."+(legal%6);}
    public static double rr(int runs,int legal){return legal==0?0:Math.round(runs*600.0/legal)/100.0;}
    private static String commentary(Ball b){if(b.wicket)return "WICKET! A breakthrough for the fielding side.";if(!b.legal)return "Extra runs; the delivery will be bowled again.";return switch(b.runs){case 0->"Dot ball.";case 1->"A quick single.";case 2->"Two runs taken.";case 3->"They come back for three.";case 4->"FOUR! Timed beautifully.";case 6->"SIX! Clean strike.";default->"Runs added.";};}
}
