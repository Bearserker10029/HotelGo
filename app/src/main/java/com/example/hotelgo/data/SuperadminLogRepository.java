package com.example.hotelgo.data;

import androidx.annotation.Nullable;
import com.example.hotelgo.model.SuperadminLog;
import com.example.hotelgo.superadmin.ChipFilter;
import java.util.ArrayList;
import java.util.List;

public final class SuperadminLogRepository {
    public static final String CATEGORY_LOGIN = "LOGIN";
    public static final String CATEGORY_CHANGES = "CHANGES";
    public static final String CATEGORY_ERRORS = "ERRORS";
    private static List<SuperadminLog> remoteLogs = new ArrayList<>();
    private SuperadminLogRepository() {}
    public static synchronized void setRemoteLogs(List<SuperadminLog> nuevos) {
        remoteLogs = nuevos == null ? new ArrayList<>() : new ArrayList<>(nuevos);
    }
    private static synchronized List<SuperadminLog> allLogs() { return new ArrayList<>(remoteLogs); }
    public static List<SuperadminLog> getLogs() { return allLogs(); }
    public static List<SuperadminLog> filter(String query, String category) {
        return filter(query, category, null);
    }

    /** Filtra por texto, por categoría (login/cambios/errores) y por rol de quien hizo la acción (null = todos). */
    public static List<SuperadminLog> filter(String query, String category, String role) {
        String q = ChipFilter.normalize(query);
        List<SuperadminLog> result = new ArrayList<>();
        for (SuperadminLog log : allLogs()) {
            if (role != null && !role.equals(log.getRole())) continue;
            if (inCategory(log, category)
                    && ChipFilter.matches(q, log.getUserName(), log.getAction(), log.getRoleLabel())) result.add(log);
        }
        return result;
    }
    private static boolean inCategory(SuperadminLog log, String category) {
        if (category == null) return true;
        boolean isLogin = ChipFilter.normalize(log.getAction()).contains("inicio de sesion");
        if (CATEGORY_LOGIN.equals(category)) return isLogin;
        if (CATEGORY_ERRORS.equals(category)) return SuperadminLog.TYPE_ERROR.equals(log.getType());
        if (CATEGORY_CHANGES.equals(category)) return !isLogin && !SuperadminLog.TYPE_ERROR.equals(log.getType());
        return true;
    }
    @Nullable public static SuperadminLog findById(int id) {
        for (SuperadminLog log : allLogs()) if (log.getId() == id) return log;
        return null;
    }
}
