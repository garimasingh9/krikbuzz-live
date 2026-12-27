package com.krikbuzz.live;
import com.krikbuzz.live.entity.*;
import com.krikbuzz.live.repository.*;
import com.krikbuzz.live.service.PredictionService;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PredictionServiceTest {
 @Test void historyQueriesOnlyTheAuthenticatedUsersRecords() {
  var predictions=mock(PredictionRepository.class);var matches=mock(MatchRepository.class);var balls=mock(BallRepository.class);var users=mock(UserRepository.class);
  var service=new PredictionService(predictions,matches,balls,users);
  service.history("fan-a","demo");
  verify(predictions).findByUserIdAndMatchIdOrderByCreatedAtDesc("fan-a","demo");
 }
 @Test void nextOverAcceptsBeforeFirstDeliveryAndLocksAfterAnyDelivery() {
  var predictions=mock(PredictionRepository.class);var matches=mock(MatchRepository.class);var balls=mock(BallRepository.class);var users=mock(UserRepository.class);
  var match=new Match("demo");match.legalBalls=6;
  when(matches.findForUpdate("demo")).thenReturn(Optional.of(match));when(predictions.save(any())).thenAnswer(i->i.getArgument(0));
  var service=new PredictionService(predictions,matches,balls,users);
  assertEquals("6-10",service.create("fan","demo",1,2,"6-10").bucket);
  when(balls.existsByMatchIdAndMatchCycleAndInningsAndOver("demo",1,1,2)).thenReturn(true);
  assertThrows(IllegalStateException.class,()->service.create("other","demo",1,2,"0-5"));
  verify(matches,times(2)).findForUpdate("demo");
 }
 @Test void rejectsInvalidBucketsAndPastOvers() {
  var predictions=mock(PredictionRepository.class);var matches=mock(MatchRepository.class);var balls=mock(BallRepository.class);var users=mock(UserRepository.class);
  var match=new Match("demo");match.legalBalls=12;when(matches.findForUpdate("demo")).thenReturn(Optional.of(match));
  var service=new PredictionService(predictions,matches,balls,users);
  assertThrows(IllegalArgumentException.class,()->service.create("fan","demo",1,2,"wrong"));
  assertThrows(IllegalStateException.class,()->service.create("fan","demo",1,1,"0-5"));
  assertThrows(IllegalStateException.class,()->service.create("fan","demo",1,4,"0-5"));
 }
}
