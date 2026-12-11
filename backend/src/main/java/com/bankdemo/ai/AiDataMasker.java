package com.bankdemo.ai;

import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class AiDataMasker {
    private static final Pattern EMAIL = Pattern.compile("\\b[\\w.%+-]+@[\\w.-]+\\.[A-Z]{2,}\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern LONG_NUMBER = Pattern.compile("(?<!\\d)\\d{10,}(?!\\d)");
    private static final Pattern CURRENCY_PREFIX = Pattern.compile("(?i)(?:₹|\\bINR\\b|\\bRs\\.?|\\brupees?\\b)\\s*$");

    public String mask(String value) {
        String withoutEmails = EMAIL.matcher(value).replaceAll("[email]");
        Matcher numbers = LONG_NUMBER.matcher(withoutEmails);
        StringBuffer masked = new StringBuffer();
        while (numbers.find()) {
            int contextStart = Math.max(0, numbers.start() - 12);
            String prefix = withoutEmails.substring(contextStart, numbers.start());
            String replacement = CURRENCY_PREFIX.matcher(prefix).find() ? numbers.group() : "[private number]";
            numbers.appendReplacement(masked, Matcher.quoteReplacement(replacement));
        }
        numbers.appendTail(masked);
        return masked.toString();
    }
}