package com.joel.chesswrapped.model;

public record TimeClassStats(
    String timeClass,
    int games,
    int wins,
    int losses,
    int draws,
    int startRating,
    int endRating

){}
