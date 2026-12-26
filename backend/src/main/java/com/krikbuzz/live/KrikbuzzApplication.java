package com.krikbuzz.live;

import com.krikbuzz.live.service.MatchService;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication @EnableScheduling
public class KrikbuzzApplication implements CommandLineRunner {
  private final MatchService matches;
  public KrikbuzzApplication(MatchService matches){this.matches=matches;}
  public static void main(String[] args){SpringApplication.run(KrikbuzzApplication.class,args);}
  public void run(String... args){matches.ensureDemo();}
}
