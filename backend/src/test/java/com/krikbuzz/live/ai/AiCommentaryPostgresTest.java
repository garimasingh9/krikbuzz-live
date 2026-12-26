package com.krikbuzz.live.ai;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.event.OutboxService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.postgresql.ds.PGSimpleDataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import java.util.*;
import java.util.concurrent.*;
import com.krikbuzz.live.websocket.OrderedBallSession;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="RUN_POSTGRES_TESTS",matches="true")
class AiCommentaryPostgresTest {
 @Test void delayedProviderDoesNotBlockIndependentOrderedDelivery() throws Exception {
  var ds=new PGSimpleDataSource();ds.setURL("jdbc:postgresql://localhost:55432/krikbuzz_test");ds.setUser("postgres");ds.setPassword("local-test-only");
  Flyway.configure().dataSource(ds).locations("classpath:db/migration").load().migrate();var jdbc=new JdbcTemplate(ds);
  jdbc.update("update commentary_jobs set next_attempt_at=current_timestamp + interval '1 day' where status in ('PENDING','RETRYABLE')");
  String id="slow-"+UUID.randomUUID();
  jdbc.update("insert into matches(id,title,team_a,team_b,status,current_innings,current_sequence,match_cycle,total_runs,wickets,legal_balls,updated_at) values (?,'test','a','b','LIVE',1,1,1,4,0,1,current_timestamp)",id);
  jdbc.update("insert into balls(match_id,seq,match_cycle,innings,over_no,ball_number,runs,is_legal,is_wicket,commentary,created_at) values (?,1,1,1,0,1,4,true,false,'fallback',current_timestamp)",id);
  jdbc.update("insert into commentary_jobs(match_id,ball_seq,status) values (?,1,'PENDING')",id);
  var entered=new CountDownLatch(1);var release=new CountDownLatch(1);var delivered=new CountDownLatch(1);
  var worker=new AiCommentaryWorker(jdbc,(instruction,input)->{entered.countDown();try{release.await(5,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}return Optional.of(input);},new OutboxService(jdbc,new ObjectMapper()),new DataSourceTransactionManager(ds),true,10000,10000);
  var executor=Executors.newSingleThreadExecutor();
  var session=new OrderedBallSession(0,executor,()->0L,(cursor,boundary)->List.of(),event->delivered.countDown(),()->{});
  try { worker.schedule();assertTrue(entered.await(5,TimeUnit.SECONDS));session.start();session.offer(Map.of("type","ball","seq",1L));assertTrue(delivered.await(2,TimeUnit.SECONDS)); }
  finally {release.countDown();session.close();worker.shutdown();executor.shutdownNow();}
 }
 @Test void processesPersistentJobAndEnqueuesUpdate() {
  var ds=new PGSimpleDataSource();ds.setURL("jdbc:postgresql://localhost:55432/krikbuzz_test");ds.setUser("postgres");ds.setPassword("local-test-only");
  Flyway.configure().dataSource(ds).locations("classpath:db/migration").load().migrate();var jdbc=new JdbcTemplate(ds);
  // This disposable database may contain jobs created by other integration tests.
  jdbc.update("update commentary_jobs set next_attempt_at=current_timestamp + interval '1 day' where status in ('PENDING','RETRYABLE')");
  String id="ai-"+UUID.randomUUID();
  jdbc.update("insert into matches(id,title,team_a,team_b,status,current_innings,current_sequence,match_cycle,total_runs,wickets,legal_balls,updated_at) values (?,'test','a','b','LIVE',1,1,1,4,0,1,current_timestamp)",id);
  jdbc.update("insert into balls(match_id,seq,match_cycle,innings,over_no,ball_number,runs,is_legal,is_wicket,commentary,created_at) values (?,1,1,1,0,1,4,true,false,'fallback',current_timestamp)",id);
  jdbc.update("insert into commentary_jobs(match_id,ball_seq,status) values (?,1,'PENDING')",id);
  var worker=new AiCommentaryWorker(jdbc,(instruction,input)->Optional.of(input),new OutboxService(jdbc,new ObjectMapper()),new DataSourceTransactionManager(ds),true,100,100);
  try { worker.processOne(); assertEquals("COMPLETED",jdbc.queryForObject("select status from commentary_jobs where match_id=?",String.class,id));
   assertEquals("gemini",jdbc.queryForObject("select commentary_source from balls where match_id=?",String.class,id));
   assertEquals(1,jdbc.queryForObject("select count(*) from outbox_events where match_id=? and event_type='commentary'",Integer.class,id));
  } finally {worker.shutdown();}
 }
}
