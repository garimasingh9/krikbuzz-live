package com.krikbuzz.live.simulator;
import com.krikbuzz.live.service.MatchService; import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Component;
@Component @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="krikbuzz.simulator-enabled",havingValue="true",matchIfMissing=true) public class DemoSimulator {final MatchService service;public DemoSimulator(MatchService s){service=s;}@Scheduled(fixedDelayString="${krikbuzz.simulator-interval-ms}",initialDelay=1500)public void tick(){service.delivery("demo");}}
