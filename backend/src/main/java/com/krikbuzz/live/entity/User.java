package com.krikbuzz.live.entity;
import jakarta.persistence.*; import java.time.Instant;
@Entity @Table(name="users") public class User {
 @Id public String id; @Column(nullable=false) public String name; @Column(nullable=false,unique=true) public String email; @Column(name="password_hash",nullable=false) public String passwordHash; @Column(nullable=false) public String role="FAN"; @Column(name="created_at",nullable=false) public Instant createdAt;
 public User(){} public User(String id,String name,String email,String hash,String role){this.id=id;this.name=name;this.email=email;this.passwordHash=hash;this.role=role;this.createdAt=Instant.now();}
}
