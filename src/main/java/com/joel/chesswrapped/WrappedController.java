package com.joel.chesswrapped;

import com.joel.chesswrapped.client.ChessComClient;
import com.joel.chesswrapped.model.ChessGame;
import com.joel.chesswrapped.model.MonthlyGames;
import com.joel.chesswrapped.model.WrappedStats;
import com.joel.chesswrapped.service.StatsService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;


@RestController
public class WrappedController {

    private final ChessComClient chessComClient;
    private final StatsService statsService;

    public WrappedController(ChessComClient chessComClient, StatsService statsService) {
        this.chessComClient = chessComClient;
        this.statsService = statsService;
    }

    @GetMapping("/api/wrapped/{username}/{year}/{month}")
    public WrappedStats wrapped(@PathVariable String username,
                                @PathVariable int year,
                                @PathVariable int month) {
        if (month < 1 || month > 12) {
            throw new IllegalArgumentException("Month must be between 1 and 12.");
        }

        MonthlyGames monthly = chessComClient.getMonthlyGames(username, year, month);

        List<ChessGame> games = (monthly == null || monthly.games() == null)
                ? List.of()
                : monthly.games();

        return statsService.calculate(username, year, month, games);
    }
}
