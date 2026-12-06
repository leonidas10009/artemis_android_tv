package com.limelight.utils;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * A power/host command configured on the Apollo server.
 *
 * <p>Apollo exposes a free-form {@code server_cmd} list. The only stable
 * contract is the position in that list, so every command keeps its original
 * {@link #index}. The label is shown exactly as the host defined it; the kind
 * is used only to choose an icon, a short helper line and the confirmation
 * wording. This avoids the old keyword search that could map "Cancel
 * shutdown" to the same index as "Shut down".</p>
 */
public final class HostCommand {

    public enum Kind {
        CANCEL_SHUTDOWN,
        SHUTDOWN,
        RESTART,
        SLEEP,
        LOGOFF,
        LOCK,
        OTHER
    }

    public final int index;
    public final String label;
    public final Kind kind;

    private HostCommand(int index, String label, Kind kind) {
        this.index = index;
        this.label = label;
        this.kind = kind;
    }

    /**
     * Classifies every valid command while keeping its original host index.
     * Known power actions are listed first (cancel before shutdown) so the
     * destructive options are never buried; all other host commands keep
     * their configured order at the end.
     */
    public static List<HostCommand> classifyAll(List<String> commands) {
        List<HostCommand> result = new ArrayList<>();
        if (commands == null) {
            return result;
        }

        for (int i = 0; i < commands.size(); i++) {
            String label = commands.get(i);
            if (label == null || label.trim().isEmpty()) {
                continue;
            }
            label = label.trim();
            result.add(new HostCommand(i, label, classify(label)));
        }

        Collections.sort(result, new Comparator<HostCommand>() {
            @Override
            public int compare(HostCommand lhs, HostCommand rhs) {
                int lhsPriority = priority(lhs.kind);
                int rhsPriority = priority(rhs.kind);
                if (lhsPriority != rhsPriority) {
                    return Integer.compare(lhsPriority, rhsPriority);
                }
                return Integer.compare(lhs.index, rhs.index);
            }
        });

        return result;
    }

    public static Kind classify(String rawLabel) {
        if (rawLabel == null) {
            return Kind.OTHER;
        }

        String label = normalize(rawLabel);
        if (label.isEmpty()) {
            return Kind.OTHER;
        }

        boolean shutdown = containsAny(label,
                "apagar", "apagado", "shutdown", "shut down", "power off",
                "poweroff", "turn off", "detener el sistema");
        boolean restart = containsAny(label,
                "reiniciar", "reinicio", "restart", "reboot");
        boolean cancel = startsWithAny(label, "cancel", "cancelar", "abort", "abortar", "anular")
                || label.contains("cancel shutdown")
                || label.contains("cancelar apagado")
                || label.contains("cancelar reinicio")
                || (shutdown && label.contains("/a"));

        // "Turn off the screen" is not a PC shutdown: show it as a custom
        // command instead of giving it the destructive confirmation text.
        if (containsAny(label, "apagar pantalla", "apagar monitor", "turn off screen",
                "screen off", "display off", "monitor off")) {
            shutdown = false;
        }

        if (cancel && (shutdown || restart)) {
            return Kind.CANCEL_SHUTDOWN;
        }
        if (shutdown) {
            return Kind.SHUTDOWN;
        }
        if (restart) {
            return Kind.RESTART;
        }
        if (containsAny(label,
                "suspender", "suspension", "sleep", "hibernar", "hibernate",
                "standby", "dormir")) {
            return Kind.SLEEP;
        }
        if (containsAny(label, "cerrar sesion", "log off", "logoff", "log out",
                "logout", "sign out", "signout")) {
            return Kind.LOGOFF;
        }
        if (containsAny(label, "bloquear", "lock")) {
            return Kind.LOCK;
        }

        return Kind.OTHER;
    }

    private static int priority(Kind kind) {
        switch (kind) {
            case CANCEL_SHUTDOWN:
                return 0;
            case SHUTDOWN:
                return 1;
            case RESTART:
                return 2;
            case SLEEP:
                return 3;
            case LOGOFF:
                return 4;
            case LOCK:
                return 5;
            case OTHER:
            default:
                return 6;
        }
    }

    /**
     * Lower-cases and removes accents and punctuation so both Spanish and
     * English host labels match the same keywords.
     */
    static String normalize(String rawLabel) {
        String normalized = Normalizer.normalize(rawLabel, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replace('_', ' ')
                .replace('-', ' ');
        return normalized.replaceAll("\\s+", " ").trim();
    }

    private static boolean containsAny(String label, String... needles) {
        for (String needle : needles) {
            if (label.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static boolean startsWithAny(String label, String... prefixes) {
        for (String prefix : prefixes) {
            if (label.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
