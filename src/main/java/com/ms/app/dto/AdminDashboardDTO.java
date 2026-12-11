package com.ms.app.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class AdminDashboardDTO {
    private int rangeDays;
    private long totalUsers;
    private long newUsers;
    private long totalSongs;
    private long newSongs;
    private long plays;
    private long previousPlays;
    private long pendingSongs;
    private long pendingArtistRequests;
    private long openReports;
    private List<DailyActivity> activity;

    @Getter
    @Setter
    public static class DailyActivity {
        private LocalDate date;
        private long uploads;
        private long plays;
    }
}
