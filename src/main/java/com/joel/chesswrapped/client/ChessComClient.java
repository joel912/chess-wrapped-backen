package com.joel.chesswrapped.client;

import com.joel.chesswrapped.model.MonthlyGames;
import org.springframework.stereotype.Component;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Component
public class ChessComClient {

    private final RestClient restClient;

    public ChessComClient() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = RestClient.builder()
                .baseUrl("https://api.chess.com/pub")
                .requestFactory(requestFactory)
                .defaultHeader("User-Agent", "ChessWrapped/1.0 (your-email@example.com)")
                .build();
    }

    public MonthlyGames getMonthlyGames(String username, int year, int month) {
        return restClient.get()
                .uri("/player/{u}/games/{y}/{m}",
                        username.toLowerCase(), year, String.format("%02d", month))
                .retrieve()
                .body(MonthlyGames.class);
    }
}