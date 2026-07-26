package com.taxscanner.api.util;

/** Phone formatting helpers shared across services. */
public final class PhoneUtils {

    private PhoneUtils() {}

    public static String digitsOnly(String phone) {
        return phone == null ? "" : phone.replaceAll("\\D", "");
    }

    public static boolean isValidKenyanWhatsapp(String phone) {
        return phone != null && phone.matches("^254\\d{9}$");
    }

    /**
     * Masks the middle of a phone number for display — e.g. "254712345341"
     * becomes "254712●●●341". Matches the masking style already used
     * throughout the mock data / API contract (keep first 6, last 3, mask
     * the rest with the same character used consistently, "●").
     */
    public static String mask(String phone) {
        if (phone == null || phone.length() < 9) return phone;
        String digits = digitsOnly(phone);
        if (digits.length() < 9) return digits;
        String head = digits.substring(0, 6);
        String tail = digits.substring(digits.length() - 3);
        int maskedLen = digits.length() - 9;
        String masked = "\u25CF".repeat(Math.max(3, maskedLen));
        return head + masked + tail;
    }
}
