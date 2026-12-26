package com.krikbuzz.live;

import com.krikbuzz.live.service.MatchService;
import com.krikbuzz.live.service.PredictionService;
import com.krikbuzz.live.service.ScorecardService;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="RUN_POSTGRES_TESTS", matches="true")
@SpringBootTest(properties={
        "spring.datasource.url=jdbc:postgresql://localhost:55432/krikbuzz_test",
        "spring.datasource.username=postgres", "spring.datasource.password=local-test-only",
        "spring.data.redis.port=56379",
        "AI_EXTERNAL_REQUESTS_ENABLED=false", "AI_COMMENTARY_ENABLED=false", "AI_MODERATION_ENABLED=false",
        "krikbuzz.simulator-enabled=false", "krikbuzz.redis-channel-prefix=krikbuzz-test-rollback"})
class DeliveryRollbackPostgresTest {
    @Autowired MatchService matches;
    @Autowired PredictionService predictions;
    @Autowired ScorecardService scorecards;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactions;

    @Test void actualDeliveryRollsBackMatchBallAndOutboxTogether() {
        String id="rollback-"+UUID.randomUUID();
        jdbc.update("insert into matches(id,title,team_a,team_b,status,current_innings,current_sequence,match_cycle,total_runs,wickets,legal_balls,updated_at) values (?, 'test','a','b','LIVE',1,0,1,0,0,0,current_timestamp)",id);
        var transaction = new TransactionTemplate(transactions);
        assertThrows(IllegalStateException.class, () -> transaction.executeWithoutResult(status -> {
            matches.delivery(id);
            assertEquals(1, jdbc.queryForObject("select count(*) from balls where match_id=?", Integer.class, id));
            assertEquals(1, jdbc.queryForObject("select count(*) from outbox_events where match_id=?", Integer.class, id));
            throw new IllegalStateException("force rollback");
        }));
        assertEquals(0L, jdbc.queryForObject("select current_sequence from matches where id=?", Long.class, id));
        assertEquals(0, jdbc.queryForObject("select count(*) from balls where match_id=?", Integer.class, id));
        assertEquals(0, jdbc.queryForObject("select count(*) from outbox_events where match_id=?", Integer.class, id));
        assertEquals(0, jdbc.queryForObject("select count(*) from commentary_jobs where match_id=?", Integer.class, id));
    }

    @Test void simultaneousDuplicatePredictionsAreSerializedByMatchLock() throws Exception {
        String id="pred-"+UUID.randomUUID();
        jdbc.update("insert into matches(id,title,team_a,team_b,status,current_innings,current_sequence,match_cycle,total_runs,wickets,legal_balls,updated_at) values (?, 'test','a','b','LIVE',1,0,1,0,0,0,current_timestamp)",id);
        var ready=new CountDownLatch(2); var start=new CountDownLatch(1); var pool=Executors.newFixedThreadPool(2);
        try {
            Callable<Boolean> submit=()->{ ready.countDown(); if(!start.await(5,TimeUnit.SECONDS))throw new IllegalStateException("start timed out");
                try { predictions.create("synthetic-fan",id,1,0,"0-5"); return true; } catch(IllegalStateException rejected) { return false; } };
            var first=pool.submit(submit); var second=pool.submit(submit); assertTrue(ready.await(5,TimeUnit.SECONDS)); start.countDown();
            var results=List.of(first.get(10,TimeUnit.SECONDS),second.get(10,TimeUnit.SECONDS));
            assertEquals(1, results.stream().filter(Boolean::booleanValue).count());
            assertEquals(1, jdbc.queryForObject("select count(*) from predictions where match_id=?",Integer.class,id));
        } finally { start.countDown(); pool.shutdownNow(); }
    }

    @Test void newMatchRecordsPlayersAndTransitionsThroughBothInnings() {
        String id="engine-"+UUID.randomUUID();
        jdbc.update("insert into matches(id,title,team_a,team_b,status,current_innings,current_sequence,match_cycle,total_runs,wickets,legal_balls,updated_at) values (?, 'test','a','b','LIVE',1,0,1,0,0,0,current_timestamp)",id);
        matches.delivery(id); var liveCard=scorecards.current(id,1);assertNotNull(liveCard.currentStriker());assertNotNull(liveCard.nonStriker());assertNotNull(liveCard.currentBowler());
        int deliveries=1;
        while(matches.get(id).currentInnings==1 && deliveries++<250) matches.delivery(id);
        var chase=matches.get(id);assertEquals(2,chase.currentInnings);
        int firstRuns=jdbc.queryForObject("select coalesce(sum(runs),0) from balls where match_id=? and match_cycle=1 and innings=1",Integer.class,id);
        assertEquals(firstRuns+1,chase.target);
        var first=scorecards.current(id,1);assertTrue(first.recordedDeliveries()>0);assertEquals(0,first.unattributedDeliveries());assertFalse(first.batting().isEmpty());assertFalse(first.bowling().isEmpty());
        while(matches.get(id).matchCycle==1 && deliveries++<500) matches.delivery(id);
        var next=matches.get(id);assertEquals(2,next.matchCycle);assertEquals(1,next.currentInnings);assertNull(next.target);
        assertEquals(next.currentSequence,jdbc.queryForObject("select count(*) from balls where match_id=?",Long.class,id));
        assertEquals(0,jdbc.queryForObject("select count(*) from balls where match_id=? and (striker_name is null or bowler_name is null)",Integer.class,id));
    }

    @Test void predictionRacingFirstDeliveryCannotBeAcceptedAfterTheDelivery() throws Exception {
        String id="ball-race-"+UUID.randomUUID();
        jdbc.update("insert into matches(id,title,team_a,team_b,status,current_innings,current_sequence,match_cycle,total_runs,wickets,legal_balls,updated_at) values (?, 'test','a','b','LIVE',1,0,1,0,0,0,current_timestamp)",id);
        var ready=new CountDownLatch(2); var start=new CountDownLatch(1); var pool=Executors.newFixedThreadPool(2);
        try {
            var delivery=pool.submit(()->{ready.countDown();if(!start.await(5,TimeUnit.SECONDS))throw new IllegalStateException("start timed out");matches.delivery(id);return true;});
            var prediction=pool.submit(()->{ready.countDown();if(!start.await(5,TimeUnit.SECONDS))throw new IllegalStateException("start timed out");try{predictions.create("race-fan",id,1,0,"0-5");return true;}catch(IllegalStateException locked){return false;}});
            assertTrue(ready.await(5,TimeUnit.SECONDS));start.countDown();assertTrue(delivery.get(10,TimeUnit.SECONDS));boolean accepted=prediction.get(10,TimeUnit.SECONDS);
            assertEquals(1,jdbc.queryForObject("select count(*) from balls where match_id=?",Integer.class,id));
            assertEquals(accepted?1:0,jdbc.queryForObject("select count(*) from predictions where match_id=?",Integer.class,id));
            if(accepted)assertEquals(1,jdbc.queryForObject("select count(*) from predictions p join balls b on b.match_id=p.match_id where p.match_id=? and p.created_at<=b.created_at",Integer.class,id));
        } finally { start.countDown();pool.shutdownNow(); }
    }
}
