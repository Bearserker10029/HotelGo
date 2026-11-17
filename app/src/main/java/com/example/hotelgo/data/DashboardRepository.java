package com.example.hotelgo.data;

import com.example.hotelgo.model.ActivityItem;
import java.util.ArrayList;
import java.util.List;

public final class DashboardRepository {
    private DashboardRepository() {}
    public static List<ActivityItem> getRecentActivity() { return new ArrayList<>(); }
}
