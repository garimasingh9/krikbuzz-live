package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Prediction;
import com.krikbuzz.live.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class PredictionService {
    private final PredictionRepository predictions;
    private final MatchRepository matches;
    private final BallRepository balls;
    private final UserRepository users;
    public PredictionService(PredictionRepository predictions, MatchRepository matches, BallRepository balls, UserRepository users) {
        this.predictions=predictions; this.matches=matches; this.balls=balls; this.users=users;
    }
    @Transactional
    public Prediction create(String user, String id, int innings, int over, String bucket) {
        if (!Set.of("0-5","6-10","11+").contains(bucket) || over < 0 || over >= 20)
            throw new IllegalArgumentException("Invalid prediction");
        var m=matches.findForUpdate(id).orElseThrow(() -> new NoSuchElementException("Match not found"));
        int currentOver=m.legalBalls/6;
        if (!"LIVE".equals(m.status) || innings!=m.currentInnings || over!=currentOver+1 ||
                balls.existsByMatchIdAndMatchCycleAndInningsAndOver(id,m.matchCycle,innings,over))
            throw new IllegalStateException("That over is already locked");
        if(predictions.existsByUserIdAndMatchIdAndMatchCycleAndInningsAndOver(user,id,m.matchCycle,innings,over))
            throw new IllegalStateException("Prediction already submitted");
        var p=new Prediction(); p.userId=user;p.matchId=id;p.matchCycle=m.matchCycle;p.innings=innings;p.over=over;p.bucket=bucket;
        return predictions.save(p);
    }
    public List<Map<String,Object>> leaderboard(String id) {
        var scores=new HashMap<String,int[]>();
        for(var p:predictions.findByMatchId(id)) { var x=scores.computeIfAbsent(p.userId,k->new int[3]); x[0]+=p.points==null?0:p.points; x[1]++; if(p.points!=null&&p.points==10)x[2]++; }
        var out=new ArrayList<Map<String,Object>>();
        scores.entrySet().stream().sorted(Comparator.<Map.Entry<String,int[]>>comparingInt(e->e.getValue()[0]).reversed().thenComparing(Map.Entry::getKey)).forEach(e->{
            var u=users.findById(e.getKey()).orElse(null); if(u!=null) { var v=e.getValue(); Map<String,Object> row=new LinkedHashMap<>(); row.put("userId",u.id);row.put("name",u.name);row.put("totalPoints",v[0]);row.put("totalPredictions",v[1]);row.put("correctPredictions",v[2]);row.put("accuracy",v[1]==0?0.0:(100.0*v[2]/v[1]));out.add(row); }
        });
        for(int i=0;i<out.size();i++)out.get(i).put("rank",i+1);
        return out;
    }
    public List<Prediction> history(String userId,String matchId) { return predictions.findByUserIdAndMatchIdOrderByCreatedAtDesc(userId,matchId); }
}
