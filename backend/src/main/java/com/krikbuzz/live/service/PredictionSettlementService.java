package com.krikbuzz.live.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.List;

@Service
public class PredictionSettlementService {
    private static final List<String> BUCKETS=List.of("0-5", "6-10", "11+");
    private final JdbcTemplate jdbc;
    private final com.krikbuzz.live.event.OutboxService outbox;
    public PredictionSettlementService(JdbcTemplate jdbc, com.krikbuzz.live.event.OutboxService outbox) { this.jdbc=jdbc; this.outbox=outbox; }
    public static String bucket(int runs) { if(runs<0)throw new IllegalArgumentException("Negative runs"); return runs<=5?"0-5":runs<=10?"6-10":"11+"; }
    public static int points(String predicted, String actual) {
        int p=BUCKETS.indexOf(predicted), a=BUCKETS.indexOf(actual);
        if(p<0||a<0)throw new IllegalArgumentException("Invalid bucket");
        return p==a?10:Math.abs(p-a)==1?3:0;
    }
    /** Must run inside the delivery transaction, while the match row is locked. */
    public int settle(String matchId, int cycle, int innings, int over) {
        Integer total=jdbc.queryForObject("select coalesce(sum(runs),0) from balls where match_id=? and match_cycle=? and innings=? and over_no=?",Integer.class,matchId,cycle,innings,over);
        int runs=total == null ? 0 : total;
        String actual=bucket(runs);
        var rows=jdbc.queryForList("select id, bucket from predictions where match_id=? and match_cycle=? and innings=? and over_no=? and status='OPEN'",matchId,cycle,innings,over);
        int settled=0;
        for(var row:rows) settled+=jdbc.update("update predictions set points=?,actual_runs=?,actual_bucket=?,status='SETTLED',scored_at=? where id=? and status='OPEN'",points((String)row.get("bucket"),actual),runs,actual,Timestamp.from(Instant.now()),row.get("id"));
        if(settled>0) {
            long eventKey=jdbc.queryForObject("select max(seq) from balls where match_id=?",Long.class,matchId);
            var standings=jdbc.queryForList("select p.user_id, u.name, coalesce(sum(p.points),0) as total_points, count(*) as total_predictions, sum(case when p.points=10 then 1 else 0 end) as correct_predictions from predictions p join users u on u.id=p.user_id where p.match_id=? group by p.user_id,u.name order by total_points desc,p.user_id",matchId);
            outbox.enqueue(matchId,"leaderboard",eventKey,java.util.Map.of("type","leaderboard","matchId",matchId,"leaderboard",standings));
        }
        return settled;
    }
}
