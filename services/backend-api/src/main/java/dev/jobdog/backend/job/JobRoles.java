package dev.jobdog.backend.job;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class JobRoles {

    public static final String EVERY_ROLE = "ALL";
    private static final List<String> ORIGINAL_SOFTWARE_VIEW = List.of("SOFTWARE", "DATA_ML", "SECURITY", "IT");
    private static final Set<String> KNOWN = Set.of(
            "SOFTWARE", "DATA_ML", "SECURITY", "IT", "QUANT_TRADING", "HARDWARE", "PRODUCT_MANAGEMENT", "SALES", "OTHER");

    private JobRoles() {
    }

    public static List<String> resolve(String requested, Boolean sweOnly) {
        if (requested == null || requested.isBlank()) {
            return Boolean.FALSE.equals(sweOnly) ? List.of() : ORIGINAL_SOFTWARE_VIEW;
        }
        if (EVERY_ROLE.equalsIgnoreCase(requested.trim())) {
            return List.of();
        }
        List<String> roles = Arrays.stream(requested.split(","))
                .map(role -> role.trim().toUpperCase(Locale.ROOT))
                .filter(KNOWN::contains)
                .distinct()
                .toList();
        return roles.isEmpty() ? ORIGINAL_SOFTWARE_VIEW : roles;
    }
}
