package com.joel.chesswrapped.service;

import com.joel.chesswrapped.model.BiggestWin;
import com.joel.chesswrapped.model.BusiestDay;
import com.joel.chesswrapped.model.ChessGame;
import com.joel.chesswrapped.model.ChessPlayer;
import com.joel.chesswrapped.model.OpeningStat;
import com.joel.chesswrapped.model.OpponentStat;
import com.joel.chesswrapped.model.TimeClassStats;
import com.joel.chesswrapped.model.WrappedStats;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class StatsService {

    private static final Set<String> DRAW_RESULTS = Set.of(
            "agreed", "repetition", "stalemate",
            "insufficient", "50move", "timevsinsufficient"
    );

    private static final Pattern ECO_URL = Pattern.compile("\\[ECOUrl \"([^\"]+)\"\\]");

    public WrappedStats calculate(String username, int year, int month, List<ChessGame> games) {

        List<ChessGame> sorted = games.stream()
                .sorted(Comparator.comparingLong(ChessGame::endTime))
                .toList();

        Map<String, List<ChessGame>> byClass = new LinkedHashMap<>();
        for (ChessGame game : sorted) {
            byClass.computeIfAbsent(game.timeClass(), k -> new ArrayList<>()).add(game);
        }

        List<TimeClassStats> classStats = new ArrayList<>();
        int totalGames = 0, wins = 0, losses = 0, draws = 0;

        for (Map.Entry<String, List<ChessGame>> entry : byClass.entrySet()) {
            TimeClassStats stats = timeClassStats(username, entry.getKey(), entry.getValue());
            classStats.add(stats);
            totalGames += stats.games();
            wins += stats.wins();
            losses += stats.losses();
            draws += stats.draws();
        }

        double winRate = totalGames == 0 ? 0 : Math.round(wins * 1000.0 / totalGames) / 10.0;

        return new WrappedStats(
                username, year, month, totalGames, wins, losses, draws, winRate, classStats,
                topOpenings(sorted),
                longestWinStreak(username, sorted),
                busiestDay(sorted),
                biggestWin(username, sorted),
                mostPlayedOpponent(username, sorted)
        );
    }

    // ---------- Stats from Step 3 ----------

    private TimeClassStats timeClassStats(String username, String timeClass, List<ChessGame> games) {
        int wins = 0, losses = 0, draws = 0;

        for (ChessGame game : games) {
            String outcome = outcome(me(username, game).result());
            switch (outcome) {
                case "win" -> wins++;
                case "draw" -> draws++;
                default -> losses++;
            }
        }

        int startRating = me(username, games.get(0)).rating();
        int endRating = me(username, games.get(games.size() - 1)).rating();

        return new TimeClassStats(timeClass, games.size(), wins, losses, draws, startRating, endRating);
    }

    // ---------- New stats ----------

    private List<OpeningStat> topOpenings(List<ChessGame> games) {
        Map<String, Integer> counts = new HashMap<>();
        for (ChessGame game : games) {
            String opening = openingName(game.pgn());
            if (opening != null) {
                counts.merge(opening, 1, Integer::sum);
            }
        }
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(3)
                .map(e -> new OpeningStat(e.getKey(), e.getValue()))
                .toList();
    }

    private int longestWinStreak(String username, List<ChessGame> games) {
        int best = 0, current = 0;
        for (ChessGame game : games) {
            if (outcome(me(username, game).result()).equals("win")) {
                current++;
                best = Math.max(best, current);
            } else {
                current = 0;
            }
        }
        return best;
    }

    private BusiestDay busiestDay(List<ChessGame> games) {
        Map<LocalDate, Integer> counts = new HashMap<>();
        for (ChessGame game : games) {
            LocalDate day = Instant.ofEpochSecond(game.endTime())
                    .atZone(ZoneOffset.UTC)
                    .toLocalDate();
            counts.merge(day, 1, Integer::sum);
        }
        return counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> new BusiestDay(e.getKey().toString(), e.getValue()))
                .orElse(null);
    }

    private BiggestWin biggestWin(String username, List<ChessGame> games) {
        ChessGame best = null;
        for (ChessGame game : games) {
            if (!outcome(me(username, game).result()).equals("win")) {
                continue;
            }
            if (best == null
                    || opponent(username, game).rating() > opponent(username, best).rating()) {
                best = game;
            }
        }
        if (best == null) {
            return null;
        }
        ChessPlayer opp = opponent(username, best);
        return new BiggestWin(opp.username(), opp.rating(), best.url());
    }

    private OpponentStat mostPlayedOpponent(String username, List<ChessGame> games) {
        Map<String, Integer> counts = new HashMap<>();
        for (ChessGame game : games) {
            counts.merge(opponent(username, game).username(), 1, Integer::sum);
        }
        return counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> new OpponentStat(e.getKey(), e.getValue()))
                .orElse(null);
    }

    // ---------- Helpers ----------

    // Which side was I playing in this game?
    private ChessPlayer me(String username, ChessGame game) {
        return game.white().username().equalsIgnoreCase(username) ? game.white() : game.black();
    }

    // And who was the other side?
    private ChessPlayer opponent(String username, ChessGame game) {
        return game.white().username().equalsIgnoreCase(username) ? game.black() : game.white();
    }

    // Chess.com has many result words. Turn them into win / draw / loss.
    private String outcome(String result) {
        if (result.equals("win")) return "win";
        if (DRAW_RESULTS.contains(result)) return "draw";
        return "loss";
    }

    // Pull the opening name out of the PGN text
    private String openingName(String pgn) {
        if (pgn == null) return null;
        Matcher matcher = ECO_URL.matcher(pgn);
        if (!matcher.find()) return null;

        String url = matcher.group(1);
        String slug = url.substring(url.lastIndexOf('/') + 1);
        slug = slug.split("-\\d")[0];
        return slug.replace("-", " ");
    }
}