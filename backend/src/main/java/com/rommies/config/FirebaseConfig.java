package com.rommies.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

@Configuration
public class FirebaseConfig {

  private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

  @Value("${firebase.service-account-json:}")
  private String serviceAccountJson;

  @PostConstruct
  public void initialize() throws IOException {
    if (!FirebaseApp.getApps().isEmpty()) {
      return;
    }

    if (serviceAccountJson != null && !serviceAccountJson.isBlank()) {
      String trimmed = serviceAccountJson.trim();
      byte[] bytes = trimmed.startsWith("{")
          ? trimmed.getBytes(StandardCharsets.UTF_8)
          : Base64.getDecoder().decode(trimmed);
      try (InputStream serviceAccount = new ByteArrayInputStream(bytes)) {
        initializeWithStream(serviceAccount);
        return;
      }
    }

    ClassPathResource resource = new ClassPathResource("serviceAccountKey.json");
    if (resource.exists()) {
      try (InputStream serviceAccount = resource.getInputStream()) {
        initializeWithStream(serviceAccount);
        return;
      }
    }

    log.warn("Firebase credentials not configured (FIREBASE_SERVICE_ACCOUNT_JSON or serviceAccountKey.json). Skipping FirebaseApp initialization.");
  }

  private void initializeWithStream(InputStream serviceAccount) throws IOException {
    FirebaseOptions options = FirebaseOptions.builder()
        .setCredentials(GoogleCredentials.fromStream(serviceAccount))
        .build();
    FirebaseApp.initializeApp(options);
  }
}