package ir.gatewayhub.payment.httplog;

import java.util.regex.Pattern;

public final class SensitiveDataMasker {
    private static final Pattern PAY_TOKEN_PATH =
            Pattern.compile("(/(?:callback|pay)/)[^/?,\\s]+");
    private static final Pattern SECRET_VALUE =
            Pattern.compile("(?i)(password|token|credential|authorization|cvv2|pin)=[^,&\\s]+");
    private static final Pattern CARD_NUMBER =
            Pattern.compile("(?<!\\d)(\\d{6})\\d{6}(\\d{4})(?!\\d)");

    private SensitiveDataMasker() {
    }

    public static String mask(String text) {
        if (text == null) {
            return null;
        }

        String masked = PAY_TOKEN_PATH.matcher(text).replaceAll("$1***");
        masked = SECRET_VALUE.matcher(masked).replaceAll("$1=***");
        return CARD_NUMBER.matcher(masked).replaceAll("$1******$2");
    }
}
