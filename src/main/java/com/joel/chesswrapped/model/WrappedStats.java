package com.joel.chesswrapped.model;

import java.util.List;

public record WrappedStats(
        String username,
        int year,
        int month,
        int totalGames,
        int wins,
        int losses,
        int draws,
        double winRate,
        List<TimeClassStats> byTimeClass,
        List<OpeningStat> topOpenings,
        int longestWinStreak,
        BusiestDay busiestDay,
        BiggestWin biggestWin,
        OpponentStat mostPlayedOpponent
) {}