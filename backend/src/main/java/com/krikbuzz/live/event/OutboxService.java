package com.krikbuzz.live.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.LinkedHashMap;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.service.MatchService;

@Service
public class OutboxService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    public OutboxService(JdbcTemplate jdbc, ObjectMapper mapper) { this.jdbc = jdbc; this.mapper = mapper; }
    public void enqueueBall(Ball b, Match m) {
        b.scoreRuns = m.totalRuns;
        b.scoreWickets = m.wickets;
        b.scoreLegalBalls = m.legalBalls;
        Map<String,Object> event = new LinkedHashMap<>();
        event.put("type", "ball"); event.put("matchId", b.matchId); event.put("seq", b.seq);
        event.put("matchCycle", b.matchCycle); event.put("innings", b.innings); event.put("over", b.over);
        event.put("ballNumber", b.ballNumber); event.put("runs", b.runs); event.put("isWicket", b.wicket);
        event.put("isLegalDelivery", b.legal); event.put("commentary", b.commentary); event.put("commentarySource", b.commentarySource); event.put("timestamp", b.createdAt.toString());
        event.put("striker",b.strikerName); event.put("nonStriker",b.nonStrikerName); event.put("bowler",b.bowlerName); event.put("batterRuns",b.batterRuns);
        event.put("score", Map.of("runs", m.totalRuns, "wickets", m.wickets, "legalBalls", m.legalBalls, "overs", MatchService.overs(m.legalBalls), "runRate", MatchService.rr(m.totalRuns, m.legalBalls)));
        enqueueBall(b.matchId, b.seq, event);
        jdbc.update("insert into commentary_jobs(match_id,ball_seq,status) select ?,?,case when (select count(*) from commentary_jobs where status in ('PENDING','RETRYABLE','PROCESSING')) < 100 then 'PENDING' else 'FALLBACK' end",b.matchId,b.seq);
    }
    public void enqueueBall(String matchId, long seq, Map<String,Object> payload) {
        enqueue(matchId,"ball",seq,payload);
    }
    public void enqueue(String matchId, String type, long eventKey, Map<String,Object> payload) {
        try {
            jdbc.update("insert into outbox_events(match_id,event_type,ball_seq,payload) values (?, ?, ?, ?)", matchId, type, eventKey, mapper.writeValueAsString(payload));
        } catch (JsonProcessingException e) { throw new IllegalStateException("Cannot serialize ball event", e); }
    }
}
