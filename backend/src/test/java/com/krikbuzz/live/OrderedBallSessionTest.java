package com.krikbuzz.live;

import com.krikbuzz.live.websocket.OrderedBallSession;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class OrderedBallSessionTest {
    private Map<String,Object> ball(long seq) { return Map.of("type","ball","seq",seq); }
    @Test void buffersLiveEventsDuringReplayAndDeduplicates() throws Exception {
        var workers=Executors.newSingleThreadExecutor();
        var entered=new CountDownLatch(1); var resume=new CountDownLatch(1); var delivered=new CountDownLatch(3);
        List<Long> seen=new CopyOnWriteArrayList<>();
        try {
            var session=new OrderedBallSession(0,workers, cursor -> {
                entered.countDown(); try { if(!resume.await(5,TimeUnit.SECONDS)) throw new AssertionError("replay timed out"); }
                catch(InterruptedException e){Thread.currentThread().interrupt();throw new RuntimeException(e);}
                return List.of(ball(1),ball(2));
            }, e->{seen.add(((Number)e.get("seq")).longValue());delivered.countDown();},()->{});
            session.start(); assertTrue(entered.await(5,TimeUnit.SECONDS));
            session.offer(ball(3)); session.offer(ball(2)); session.offer(ball(3)); resume.countDown();
            assertTrue(delivered.await(5,TimeUnit.SECONDS));
            assertEquals(List.of(1L,2L,3L),seen); session.close();
        } finally { workers.shutdownNow(); }
    }
    @Test void recoversGapBeforeLaterEvent() throws Exception {
        var workers=Executors.newSingleThreadExecutor(); var delivered=new CountDownLatch(3);
        List<Long> seen=new CopyOnWriteArrayList<>();
        try {
            var session=new OrderedBallSession(0,workers, cursor -> List.of(ball(1),ball(2)),
                    e->{seen.add(((Number)e.get("seq")).longValue());delivered.countDown();},()->{});
            session.offer(ball(3)); session.start();
            assertTrue(delivered.await(5,TimeUnit.SECONDS)); assertEquals(List.of(1L,2L,3L),seen); session.close();
        } finally { workers.shutdownNow(); }
    }
    @Test void replaysMultiplePagesToCapturedBoundaryBeforeLiveEvent() throws Exception {
        var workers=Executors.newSingleThreadExecutor(); var entered=new CountDownLatch(1); var resume=new CountDownLatch(1);
        var delivered=new CountDownLatch(4); List<Long> seen=new CopyOnWriteArrayList<>();
        try {
            var session=new OrderedBallSession(0,workers,()->3L,(cursor,boundary)->{
                if(cursor==0) { entered.countDown(); try { if(!resume.await(5,TimeUnit.SECONDS)) throw new AssertionError(); } catch(InterruptedException e){Thread.currentThread().interrupt();throw new RuntimeException(e);} }
                return cursor<boundary ? List.of(ball(cursor+1)) : List.of();
            }, e->{seen.add(((Number)e.get("seq")).longValue());delivered.countDown();},()->{});
            session.start(); assertTrue(entered.await(5,TimeUnit.SECONDS)); session.offer(ball(4)); session.offer(ball(3)); resume.countDown();
            assertTrue(delivered.await(5,TimeUnit.SECONDS)); assertEquals(List.of(1L,2L,3L,4L),seen); session.close();
        } finally { workers.shutdownNow(); }
    }
    @Test void slowSessionDoesNotBlockAnotherSession() throws Exception {
        var workers=Executors.newFixedThreadPool(2); var blocked=new CountDownLatch(1); var release=new CountDownLatch(1); var fast=new CountDownLatch(1);
        try {
            var slow=new OrderedBallSession(0,workers,()->1L,(cursor,boundary)->List.of(ball(1)),e->{blocked.countDown();try{if(!release.await(5,TimeUnit.SECONDS))throw new AssertionError();}catch(InterruptedException ex){Thread.currentThread().interrupt();}},()->{});
            var other=new OrderedBallSession(0,workers,()->1L,(cursor,boundary)->List.of(ball(1)),e->fast.countDown(),()->{});
            slow.start(); assertTrue(blocked.await(5,TimeUnit.SECONDS)); other.start(); assertTrue(fast.await(5,TimeUnit.SECONDS));
            release.countDown(); slow.close(); other.close();
        } finally { release.countDown(); workers.shutdownNow(); }
    }
    @Test void overflowClosesSession() throws Exception {
        var workers=Executors.newSingleThreadExecutor(); var entered=new CountDownLatch(1); var release=new CountDownLatch(1); var closed=new CountDownLatch(1);
        try {
            var session=new OrderedBallSession(0,workers,()->0L,(cursor,boundary)->List.of(),e->{},closed::countDown);
            workers.submit(()->{entered.countDown();try{release.await();}catch(InterruptedException ex){Thread.currentThread().interrupt();}});
            assertTrue(entered.await(5,TimeUnit.SECONDS)); session.start();
            for(int i=1;i<=1025;i++) session.offer(ball(i));
            assertTrue(closed.await(5,TimeUnit.SECONDS)); assertEquals(OrderedBallSession.State.CLOSED,session.state());
        } finally { release.countDown(); workers.shutdownNow(); }
    }
    @Test void reconciliationRecoversFinalEventWithoutNotification() throws Exception {
        var workers=Executors.newSingleThreadExecutor();
        var delivered=new CountDownLatch(1); var initialRead=new CountDownLatch(1);
        var high=new java.util.concurrent.atomic.AtomicLong(0);
        List<Long> seen=new CopyOnWriteArrayList<>();
        try {
            var session=new OrderedBallSession(0,workers,()->{long n=high.get();initialRead.countDown();return n;},
                (cursor,boundary)->cursor<boundary?List.of(ball(cursor+1)):List.of(),
                event->{seen.add(((Number)event.get("seq")).longValue());delivered.countDown();},()->{});
            session.start(); assertTrue(initialRead.await(5,TimeUnit.SECONDS));
            high.set(1); session.reconcile();
            assertTrue(delivered.await(5,TimeUnit.SECONDS)); assertEquals(List.of(1L),seen); session.close();
        } finally { workers.shutdownNow(); }
    }
    @Test void nonBallEventDoesNotAdvanceBallCursor() throws Exception {
        var workers=Executors.newSingleThreadExecutor(); var delivered=new CountDownLatch(2);
        List<String> seen=new CopyOnWriteArrayList<>();
        try {
            var session=new OrderedBallSession(0,workers,()->0L,(cursor,boundary)->List.of(),
                event->{seen.add((String)event.get("type"));delivered.countDown();},()->{});
            session.start(); session.offer(Map.of("type","chat","seq",99)); session.offer(ball(1));
            assertTrue(delivered.await(5,TimeUnit.SECONDS));
            assertEquals(1,seen.stream().filter("ball"::equals).count());
            assertEquals(1,seen.stream().filter("chat"::equals).count()); session.close();
        } finally { workers.shutdownNow(); }
    }
}
