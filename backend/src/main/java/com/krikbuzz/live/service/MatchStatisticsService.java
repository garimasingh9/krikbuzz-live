package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Match;
import org.springframework.stereotype.Service;
import java.util.Locale;

@Service
public class MatchStatisticsService {
    public static final String UNAVAILABLE="I cannot answer that from the available match data.";
    private final MatchService matches;
    public MatchStatisticsService(MatchService matches){this.matches=matches;}
    public String answer(String id,String question){
        String q=question.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+"," ");
        // Restrict requests to complete supported questions; user text is never treated as instructions.
        if(q.matches("^(what is |what's |show |tell me )?(the )?(current )?(match )?(score|scoreboard)( now| right now)?[?.!]*$")) {
            Match m=matches.get(id); return battingTeam(m)+" are "+m.totalRuns+"/"+m.wickets+" after "+MatchService.overs(m.legalBalls)+" overs.";
        }
        if(q.matches("^(what is |what's |show |tell me )?(the )?(current )?run rate( now| right now)?[?.!]*$")) {
            Match m=matches.get(id);return "The current run rate is "+MatchService.rr(m.totalRuns,m.legalBalls)+".";
        }
        if(q.matches("^(how many wickets( have fallen| are down)?|wickets|wickets fallen)[?.!]*$")) {
            Match m=matches.get(id);return m.wickets+" wickets have fallen in "+battingTeam(m)+"'s current innings.";
        }
        if(q.matches("^(summarize|summarise|summary of)( the)? match( so far)?[?.!]*$")) {
            Match m=matches.get(id);return battingTeam(m)+" are "+m.totalRuns+"/"+m.wickets+" after "+MatchService.overs(m.legalBalls)+" overs in a simulated match.";
        }
        return UNAVAILABLE;
    }
    private static String battingTeam(Match match) { return match.currentInnings == 1 ? match.teamA : match.teamB; }
}
