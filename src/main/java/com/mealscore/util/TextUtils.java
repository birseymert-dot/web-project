package com.mealscore.util;

/** Small helpers for Turkish-friendly search and display. */
public final class TextUtils {

    private TextUtils() {
    }

    /**
     * Lower-cases and removes Turkish special letters so that "corba", "ÇORBA" and "Çorba" all match.
     * Uses Character.toLowerCase (locale independent) to avoid the Turkish dotless-i problem.
     */
    public static String fold(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length());
        for (char c : text.trim().toCharArray()) {
            switch (c) {
                case 'ç', 'Ç' -> sb.append('c');
                case 'ğ', 'Ğ' -> sb.append('g');
                case 'ı', 'I', 'İ', 'i' -> sb.append('i');
                case 'ö', 'Ö' -> sb.append('o');
                case 'ş', 'Ş' -> sb.append('s');
                case 'ü', 'Ü' -> sb.append('u');
                case 'â', 'Â' -> sb.append('a');
                case 'î', 'Î' -> sb.append('i');
                case 'û', 'Û' -> sb.append('u');
                default -> sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString();
    }

    /** Trims the text and returns null for blank values. */
    public static String trimToNull(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** "Mehmet Kaya" -> "Mehmet K." (privacy friendly author name shown under comments). */
    public static String shortName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "Anonymous";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0];
        }
        return parts[0] + " " + parts[parts.length - 1].charAt(0) + ".";
    }
}
