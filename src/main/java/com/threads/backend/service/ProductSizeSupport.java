package com.threads.backend.service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

// Size rules shared by variant creation, sorting and sample data.
// A size is plain text: letter sizes (S, XL), waist sizes (30, 32) or ONE SIZE.
public final class ProductSizeSupport {

    // Letter sizes in display order; anything else sorts after them.
    private static final List<String> LETTER_ORDER = List.of(
            "XXS", "XS", "S", "M", "L", "XL", "XXL", "XXXL");

    public static final List<String> TOP_SIZES =
            List.of("S", "M", "L", "XL", "XXL");

    public static final List<String> WAIST_SIZES =
            List.of("28", "30", "32", "34", "36", "38");

    // Numeric sizes first (28, 30, ...), then letter sizes (S ... XXXL), then the rest.
    public static final Comparator<String> DISPLAY_ORDER =
            Comparator.comparingInt(ProductSizeSupport::group)
                    .thenComparingInt(ProductSizeSupport::position)
                    .thenComparing(Comparator.naturalOrder());

    private ProductSizeSupport() {
    }

    // Trims, collapses spaces and upper-cases, so "xl" and " XL " are the same size.
    public static String normalize(String size) {
        return size.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    private static boolean isNumeric(String size) {
        return size.chars().allMatch(Character::isDigit);
    }

    private static int group(String size) {
        if (isNumeric(size)) {
            return 0;
        }
        return LETTER_ORDER.contains(size) ? 1 : 2;
    }

    private static int position(String size) {
        if (isNumeric(size)) {
            return Integer.parseInt(size);
        }
        int index = LETTER_ORDER.indexOf(size);
        return index >= 0 ? index : 0;
    }
}
