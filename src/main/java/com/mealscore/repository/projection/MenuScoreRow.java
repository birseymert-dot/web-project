package com.mealscore.repository.projection;

/** Overall day score: average of all ratings of one menu. */
public record MenuScoreRow(Long menuId, Double average, Long count) {
}
