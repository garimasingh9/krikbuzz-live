package com.krikbuzz.live;

import com.krikbuzz.live.service.PredictionSettlementService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.postgresql.ds.PGSimpleDataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="RUN_POSTGRES_TESTS",matches="true")
class PredictionSettlementPostgresTest {
    @Test void simultaneousSettlementUnderMatchLockRunsOnce() throws Exception {
        var ds=new PGSimpleDataSource(); ds.setURL("jdbc:postgresql://localhost:55432/krikbuzz_test"); ds.setUser("postgres"); ds.setPassword("local-test-only");
        Flyway.configure().dataSource(ds).locations("classpath:db/migration").load().migrate();
        var jdbc=new JdbcTemplate(ds); var tx=new TransactionTemplate(new DataSourceTransactionManager(ds));
        String match="race-"+UUID.randomUUID();
        jdbc.update("insert into matches(id,title,team_a,team_b,status,current_innings,current_sequence,match_cycle,total_runs,wickets,legal_balls,updated_at) values (?, 'test','a','b','LIVE',1,1,1,4,0,1,current_timestamp)",match);
        jdbc.update("insert into predictions(user_id,match_id,match_cycle,innings,over_no,bucket,status,created_at) values (?,?,1,1,0,'0-5','OPEN',current_timestamp)","race-fan",match);
        jdbc.update("insert into balls(match_id,seq,match_cycle,innings,over_no,ball_number,runs,is_legal,is_wicket,commentary,created_at) values (?,1,1,1,0,1,4,true,false,'four',current_timestamp)",match);
        var service=new PredictionSettlementService(jdbc,new com.krikbuzz.live.event.OutboxService(jdbc,new com.fasterxml.jackson.databind.ObjectMapper()));
        var ready=new CountDownLatch(2); var start=new CountDownLatch(1); var pool=Executors.newFixedThreadPool(2);
        try {
            Callable<Integer> task=()->{ready.countDown(); if(!start.await(5,TimeUnit.SECONDS))throw new IllegalStateException("start timed out");
                return tx.execute(status->{jdbc.queryForObject("select id from matches where id=? for update",String.class,match);return service.settle(match,1,1,0);});};
            var one=pool.submit(task); var two=pool.submit(task); assertTrue(ready.await(5,TimeUnit.SECONDS)); start.countDown();
            var results=new ArrayList<>(List.of(one.get(10,TimeUnit.SECONDS),two.get(10,TimeUnit.SECONDS))); Collections.sort(results);
            assertEquals(List.of(0,1),results);
            assertEquals(1,jdbc.queryForObject("select count(*) from predictions where match_id=? and status='SETTLED' and points=10",Integer.class,match));
            assertEquals(1,jdbc.queryForObject("select count(*) from outbox_events where match_id=? and event_type='leaderboard'",Integer.class,match));
        } finally { start.countDown(); pool.shutdownNow(); }
    }

    @Test void settlesStoredRunsOnceAndRollsBackTogether() {
        var ds=new PGSimpleDataSource(); ds.setURL("jdbc:postgresql://localhost:55432/krikbuzz_test"); ds.setUser("postgres"); ds.setPassword("local-test-only");
        Flyway.configure().dataSource(ds).locations("classpath:db/migration").load().migrate();
        var jdbc=new JdbcTemplate(ds); var tx=new TransactionTemplate(new DataSourceTransactionManager(ds));
        String match="test-"+UUID.randomUUID();
        jdbc.update("insert into matches(id,title,team_a,team_b,status,current_innings,current_sequence,match_cycle,total_runs,wickets,legal_balls,updated_at) values (?, 'test','a','b','LIVE',1,0,1,0,0,0,current_timestamp)",match);
        for(int i=0;i<3;i++) jdbc.update("insert into predictions(user_id,match_id,match_cycle,innings,over_no,bucket,status,created_at) values (?,?,1,1,0,?,'OPEN',current_timestamp)","fan"+i,match,List.of("0-5","6-10","11+").get(i));
        jdbc.update("insert into balls(match_id,seq,match_cycle,innings,over_no,ball_number,runs,is_legal,is_wicket,commentary,created_at) values (?,1,1,1,0,1,4,true,false,'four',current_timestamp),(?,2,1,1,0,2,1,false,false,'extra',current_timestamp)",match,match);
        var service=new PredictionSettlementService(jdbc,new com.krikbuzz.live.event.OutboxService(jdbc,new com.fasterxml.jackson.databind.ObjectMapper()));
        assertThrows(IllegalStateException.class,()->tx.executeWithoutResult(s->{assertEquals(3,service.settle(match,1,1,0));throw new IllegalStateException("rollback");}));
        assertEquals(3,jdbc.queryForObject("select count(*) from predictions where match_id=? and status='OPEN'",Integer.class,match));
        tx.executeWithoutResult(s->assertEquals(3,service.settle(match,1,1,0)));
        assertEquals(List.of(10,3,0),jdbc.queryForList("select points from predictions where match_id=? order by user_id",Integer.class,match));
        assertEquals(3,jdbc.queryForObject("select count(*) from predictions where match_id=? and actual_runs=5",Integer.class,match));
        tx.executeWithoutResult(s->assertEquals(0,service.settle(match,1,1,0)));
    }
}
