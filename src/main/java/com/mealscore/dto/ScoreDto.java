package com.mealscore.dto;

/**
 * An average score (rounded to 2 decimals, null when there are no ratings) and the number of ratings.
 */
public record ScoreDto(Double average, long count) {

    public static final ScoreDto EMPTY = new ScoreDto(null, 0);

    public static ScoreDto of(Double average, Long count) {
        if (average == null || count == null || count == 0) {
            return EMPTY;
        }
        return new ScoreDto(Math.round(average * 100.0) / 100.0, count);
    }
}
