package com.krikbuzz.live.entity;
import jakarta.persistence.*; import java.time.Instant;
@Entity @Table(name="matches") public class Match {
 @Id public String id; public String title; @Column(name="team_a") public String teamA; @Column(name="team_b") public String teamB; public String status; @Column(name="current_innings") public int currentInnings=1; @Column(name="current_sequence") public long currentSequence; @Column(name="match_cycle") public int matchCycle=1; @Column(name="total_runs") public int totalRuns; public int wickets; @Column(name="legal_balls") public int legalBalls; public Integer target; @Column(name="updated_at") public Instant updatedAt=Instant.now();
 public Match(){} public Match(String id){this.id=id;title="Harbor Hawks vs Metro Meteors";teamA="Harbor Hawks";teamB="Metro Meteors";status="LIVE";}
}
