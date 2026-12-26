package com.krikbuzz.live.repository; import com.krikbuzz.live.entity.ChatMessage; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface ChatRepository extends JpaRepository<ChatMessage,Long>{List<ChatMessage> findTop50ByMatchIdOrderByCreatedAtDesc(String id);}
