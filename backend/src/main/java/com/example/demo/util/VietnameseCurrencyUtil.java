package com.example.demo.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Chuyển đổi số tiền VNĐ sang chữ tiếng Việt phục vụ hiển thị và in biên lai.
 */
public final class VietnameseCurrencyUtil {

    private static final String[] DIGITS = {
            "không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín"
    };

    private static final String[] SCALES = {
            "", "nghìn", "triệu", "tỷ", "nghìn tỷ", "triệu tỷ"
    };

    private VietnameseCurrencyUtil() {
    }

    public static String toWords(BigDecimal amount) {
        if (amount == null) {
            return "Không đồng";
        }
        long value = amount.setScale(0, RoundingMode.HALF_UP).longValue();
        if (value == 0) {
            return "Không đồng";
        }

        boolean negative = value < 0;
        if (negative) {
            value = Math.abs(value);
        }

        StringBuilder result = new StringBuilder();
        int scaleIndex = 0;
        boolean hasLowerGroup = false;

        while (value > 0) {
            int group = (int) (value % 1000);
            value /= 1000;

            if (group > 0) {
                boolean readZeroHundred = value > 0;
                String groupText = readThreeDigits(group, readZeroHundred);
                String scaleText = scaleIndex < SCALES.length ? SCALES[scaleIndex] : "";

                StringBuilder chunk = new StringBuilder(groupText);
                if (!scaleText.isEmpty()) {
                    chunk.append(" ").append(scaleText);
                }
                if (hasLowerGroup) {
                    chunk.append(" ");
                }
                result.insert(0, chunk);
                hasLowerGroup = true;
            }
            scaleIndex++;
        }

        String text = result.toString().trim().replaceAll("\\s+", " ");
        if (negative) {
            text = "âm " + text;
        }
        if (text.isEmpty()) {
            return "Không đồng";
        }
        return Character.toUpperCase(text.charAt(0)) + text.substring(1) + " đồng";
    }

    private static String readThreeDigits(int number, boolean readZeroHundred) {
        int hundreds = number / 100;
        int tens = (number % 100) / 10;
        int ones = number % 10;

        StringBuilder sb = new StringBuilder();

        if (hundreds > 0 || readZeroHundred) {
            sb.append(DIGITS[hundreds]).append(" trăm");
            if (tens == 0 && ones > 0) {
                sb.append(" linh");
            }
        }

        if (tens > 1) {
            appendWithSpace(sb, DIGITS[tens] + " mươi");
            if (ones == 1) {
                appendWithSpace(sb, "mốt");
            } else if (ones == 5) {
                appendWithSpace(sb, "lăm");
            } else if (ones > 0) {
                appendWithSpace(sb, DIGITS[ones]);
            }
        } else if (tens == 1) {
            appendWithSpace(sb, "mười");
            if (ones == 5) {
                appendWithSpace(sb, "lăm");
            } else if (ones > 0) {
                appendWithSpace(sb, DIGITS[ones]);
            }
        } else if (ones > 0) {
            appendWithSpace(sb, DIGITS[ones]);
        }

        return sb.toString();
    }

    private static void appendWithSpace(StringBuilder sb, String text) {
        if (!sb.isEmpty()) {
            sb.append(" ");
        }
        sb.append(text);
    }
}
