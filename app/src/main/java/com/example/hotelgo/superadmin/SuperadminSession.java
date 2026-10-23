package com.example.hotelgo.superadmin;

import android.content.Context;
import android.content.SharedPreferences;

public final class SuperadminSession {

    public static final String PREFS_NAME = "SuperadminPrefs";
    private static final String KEY_OPEN_COUNT = "open_count";
    private static final String KEY_LAST_TAB_INDEX = "last_tab_index";
    private static final String KEY_LAST_HOTEL_FILTER = "last_hotel_filter";

    private SuperadminSession() {
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static int getOpenCount(Context context) {
        return getPrefs(context).getInt(KEY_OPEN_COUNT, 0);
    }

    public static int incrementAndGetOpenCount(Context context) {
        int count = getOpenCount(context) + 1;
        getPrefs(context).edit().putInt(KEY_OPEN_COUNT, count).apply();
        return count;
    }

    /** Se guarda la posición de la pestaña (0-3), no el R.id, porque los ids cambian entre compilaciones. */
    public static void saveLastTab(Context context, int tabIndex) {
        getPrefs(context).edit().putInt(KEY_LAST_TAB_INDEX, tabIndex).apply();
    }

    public static int getLastTab(Context context) {
        return getPrefs(context).getInt(KEY_LAST_TAB_INDEX, 0);
    }

    public static void saveLastHotelFilter(Context context, int chipIndex) {
        getPrefs(context).edit().putInt(KEY_LAST_HOTEL_FILTER, chipIndex).apply();
    }

    public static int getLastHotelFilter(Context context) {
        return getPrefs(context).getInt(KEY_LAST_HOTEL_FILTER, 0);
    }
}