package com.krikbuzz.live.entity;
import jakarta.persistence.*; import java.time.Instant;
@Entity @Table(name="chat_messages") public class ChatMessage {@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id; @Column(name="match_id") public String matchId; @Column(name="user_id") public String userId; @Column(name="display_name") public String displayName; public String text; @Column(name="created_at") public Instant createdAt=Instant.now(); public ChatMessage(){}}
