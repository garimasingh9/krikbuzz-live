package com.krikbuzz.live.repository;
import com.krikbuzz.live.entity.Match; import jakarta.persistence.LockModeType; import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import java.util.Optional;
public interface MatchRepository extends JpaRepository<Match,String>{
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select m from Match m where m.id = :id") Optional<Match> findForUpdate(@Param("id") String id);
}
