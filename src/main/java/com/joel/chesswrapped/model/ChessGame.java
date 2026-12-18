package com.joel.chesswrapped.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ChessGame(
        String url,
        boolean rated,
        String pgn,
        @JsonProperty("time_class") String timeClass,
        @JsonProperty("time_control") String timeControl,
        @JsonProperty("end_time") long endTime,
        ChessPlayer white,
        ChessPlayer black
) {}