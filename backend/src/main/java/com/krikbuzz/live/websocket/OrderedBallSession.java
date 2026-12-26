package com.krikbuzz.live.websocket;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongFunction;
import java.util.function.Consumer;
import java.util.function.BiFunction;
import java.util.function.LongSupplier;

/** Serializes a single session's replay and live notifications. */
public final class OrderedBallSession {
    public enum State { REPLAYING, DRAINING, LIVE, CLOSED }
    private static final int CAPACITY = 1024;
    private final Executor executor;
    private final BiFunction<Long,Long,List<Map<String,Object>>> history;
    private final LongSupplier highWater;
    private final Consumer<Map<String,Object>> sender;
    private final Runnable onClose;
    private final NavigableMap<Long,Map<String,Object>> pending = new TreeMap<>();
    private final Deque<Map<String,Object>> notifications = new ArrayDeque<>();
    private final AtomicBoolean running = new AtomicBoolean();
    private long cursor;
    private boolean replayRequested = true;
    private volatile State state = State.REPLAYING;

    public OrderedBallSession(long since, Executor executor, LongFunction<List<Map<String,Object>>> history,
                              Consumer<Map<String,Object>> sender, Runnable onClose) {
        this(since,executor,()->Long.MAX_VALUE,(cursor, boundary)->history.apply(cursor).stream().filter(e->((Number)e.get("seq")).longValue()>cursor).toList(),sender,onClose);
    }
    public OrderedBallSession(long since, Executor executor, LongSupplier highWater, BiFunction<Long,Long,List<Map<String,Object>>> history,
                              Consumer<Map<String,Object>> sender, Runnable onClose) {
        this.cursor=since; this.executor=executor; this.highWater=highWater; this.history=history; this.sender=sender; this.onClose=onClose;
    }
    public void start() { schedule(); }
    public void offer(Map<String,Object> event) {
        if (!"ball".equals(event.get("type"))) {
            synchronized(this) {
                if(state==State.CLOSED)return;
                if(notifications.size()>=CAPACITY) { close(); return; }
                notifications.addLast(event);
            }
            schedule(); return;
        }
        Object value=event.get("seq");
        if (!(value instanceof Number)) return;
        synchronized (this) {
            if (state == State.CLOSED) return;
            long seq=((Number)value).longValue();
            if (seq <= cursor) return;
            if (!pending.containsKey(seq) && pending.size() >= CAPACITY) { close(); return; }
            pending.put(seq, event);
        }
        schedule();
    }
    public void reconcile() { synchronized(this) { if(state==State.CLOSED)return; replayRequested=true; } schedule(); }
    public State state() { return state; }
    public void close() { boolean notify; synchronized(this) { notify=state!=State.CLOSED; state=State.CLOSED; pending.clear(); notifications.clear(); } if(notify) onClose.run(); }
    private void schedule() {
        if (running.compareAndSet(false,true)) {
            try { executor.execute(this::drain); }
            catch (RejectedExecutionException e) { running.set(false); close(); }
        }
    }
    private void drain() {
        try {
            while (true) {
                boolean fetch;
                long last;
                synchronized(this) {
                    if(state==State.CLOSED)return;
                    fetch=replayRequested || (!pending.isEmpty() && pending.firstKey()>cursor+1);
                    replayRequested=false; last=cursor;
                    if(fetch) state=State.REPLAYING;
                }
                if(fetch) {
                    long boundary=highWater.getAsLong();
                    synchronized(this) { if(state==State.CLOSED)return; state=State.DRAINING; }
                    while (last < boundary) {
                    List<Map<String,Object>> replay=history.apply(last,boundary);
                    if(replay.isEmpty()) { if(boundary != Long.MAX_VALUE) { close(); return; } break; }
                    for(var event:replay) {
                        long seq=((Number)event.get("seq")).longValue();
                        synchronized(this) {
                            if(state==State.CLOSED)return;
                            if(seq<=cursor)continue;
                            if(seq!=cursor+1) { close(); return; }
                            pending.remove(seq);
                        }
                        sender.accept(event);
                        synchronized(this) { cursor=seq; last=seq; }
                    }
                    }
                }
                Map<String,Object> next;
                synchronized(this) {
                    if(state==State.CLOSED)return;
                    pending.headMap(cursor,true).clear();
                    next=pending.remove(cursor+1);
                    if(next==null) { next=notifications.pollFirst(); if(next==null){ state=State.LIVE; return; } }
                }
                sender.accept(next);
                if("ball".equals(next.get("type"))) synchronized(this) { cursor=((Number)next.get("seq")).longValue(); }
            }
        } catch (RuntimeException ex) { close(); }
        finally {
            running.set(false);
            boolean again;
            synchronized(this) { again=state!=State.CLOSED && (replayRequested || pending.containsKey(cursor+1) || !notifications.isEmpty()); }
            if(again) schedule();
        }
    }
}
