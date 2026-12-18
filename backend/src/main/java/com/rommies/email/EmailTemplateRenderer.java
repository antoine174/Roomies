package com.rommies.email;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class EmailTemplateRenderer {

    private static final String TEMPLATE_ROOT = "templates/mail/";
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{([a-zA-Z0-9_.-]+)}}");

    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private final String appUrl;

    public EmailTemplateRenderer(@Value("${app.url:http://localhost:5173}") String appUrl) {
        this.appUrl = validateHttpUrl(appUrl).replaceAll("/+$", "");
    }

    public SafeHtml renderFragment(String templateName, Map<String, Object> variables) {
        return SafeHtml.of(render(templateName, variables));
    }

    public String render(String templateName, Map<String, Object> variables) {
        String template = loadTemplate(templateName);
        Map<String, Object> merged = new HashMap<>(variables);
        merged.putIfAbsent("appUrl", appUrl);

        Matcher matcher = PLACEHOLDER_PATTERN.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            if (!merged.containsKey(key)) {
                throw new IllegalStateException(
                        "Missing email template placeholder '{{" + key + "}}' in " + templateName);
            }
            Object raw = merged.get(key);
            String replacement = (raw instanceof SafeHtml safe)
                    ? safe.html()
                    : SafeHtml.escape(raw == null ? "" : raw.toString());
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    public String validateHttpUrl(String url) {
        if (!EmailFormats.hasText(url) || (!url.startsWith("http://") && !url.startsWith("https://"))) {
            throw new IllegalArgumentException("Email URL must start with http:// or https://");
        }
        return url.trim();
    }

    public String getAppUrl() {
        return appUrl;
    }

    private String loadTemplate(String templateName) {
        return cache.computeIfAbsent(templateName, name -> {
            ClassPathResource resource = new ClassPathResource(TEMPLATE_ROOT + name);
            try {
                return resource.getContentAsString(StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new IllegalStateException("Failed to load email template: " + name, e);
            }
        });
    }
}
