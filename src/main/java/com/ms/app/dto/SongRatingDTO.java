package com.ms.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class SongRatingDTO {
    private double averageRating;
    private long ratingCount;
    private Integer userRating;
}
