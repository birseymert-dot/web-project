package com.mealscore.repository.projection;

import java.time.LocalDate;

public record DateScoreRow(LocalDate date, Double average, Long count) {
}
