package de.geldeffekt;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Erkennt Geld-Nachrichten und liest den Betrag aus. */
public final class MoneyParser {
    public record Payment(double amount, String from) {}

    private static final String AMOUNT =
            "\\$?\\s?(?<zahl>\\d[\\d.,]*)\\s?(?<einheit>Tsd\\.?|Mio\\.?|Mrd\\.?|Bio\\.?|[KMBT])?\\s?\\$?";
    // Nur Symbole oder "HugoSMP" davor, damit Spieler-Chat nichts ausloest.
    private static final String PREFIX = "[^\\p{L}\\p{N}:]{0,8}(?:HugoSMP[^\\p{L}\\p{N}:]{1,8})?";

    private final List<Pattern> patterns = new ArrayList<>();

    public MoneyParser(List<String> lines) {
        for (String line : lines) {
            if (line.isBlank() || line.startsWith("#")) continue;
            try {
                patterns.add(Pattern.compile(line.strip().replace("{BETRAG}", AMOUNT).replace("{PREFIX}", PREFIX),
                        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
            } catch (IllegalArgumentException e) {
                GeldEffektClient.LOG.warn("Ungueltiges Muster: {}", line, e);
            }
        }
    }

    public Payment parse(String raw) {
        String text = raw.replaceAll("\u00a7.", "").strip();
        for (Pattern p : patterns) {
            Matcher m = p.matcher(text);
            if (!m.find()) continue;
            try {
                double amount = number(m.group("zahl"), m.group("einheit"));
                String name = m.namedGroups().containsKey("name") ? m.group("name") : null;
                if (amount > 0) return new Payment(amount, name);
            } catch (IllegalArgumentException ignored) {
                // naechstes Muster versuchen
            }
        }
        return null;
    }

    static double number(String s, String unit) {
        s = s.replaceAll("[.,]+$", "");
        String u = unit == null ? "" : unit.toLowerCase(Locale.ROOT).replace(".", "");
        int last = Math.max(s.lastIndexOf('.'), s.lastIndexOf(','));
        if (last >= 0) {
            char sep = s.charAt(last);
            boolean mixed = s.indexOf('.') >= 0 && s.indexOf(',') >= 0;
            boolean repeated = s.indexOf(sep) != last;
            boolean thousands = !mixed && (repeated || (u.isEmpty() && s.length() - last - 1 == 3));
            s = thousands ? s.replaceAll("[.,]", "")
                    : s.substring(0, last).replaceAll("[.,]", "") + "." + s.substring(last + 1);
        }
        double factor = switch (u) {
            case "k", "tsd" -> 1e3;
            case "m", "mio" -> 1e6;
            case "b", "mrd" -> 1e9;
            case "t", "bio" -> 1e12;
            default -> 1;
        };
        return Double.parseDouble(s) * factor;
    }
}
