package com.nimuapp.calendar.sync.infrastructure.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Firebase for the push notifications, with the same credentials as nimuapp-cronjob: the secret mounted in Cloud
 * Run or, locally, firebase-service-account.json in the classpath. Without them the service still syncs; only
 * the push notifications are not sent.
 */
@Slf4j
@Configuration
public class FirebaseConfig {

    private static final Path SECRET = Path.of("/secret/firebase-service-account");

    @PostConstruct
    public void initialize() throws IOException {
        if (!FirebaseApp.getApps().isEmpty()) {
            return;
        }
        try (InputStream serviceAccount = credentials()) {
            if (serviceAccount == null) {
                log.error("Firebase credentials not found (secret or firebase-service-account.json): push notifications are disabled");
                return;
            }
            FirebaseApp.initializeApp(FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .build());
            log.info("Firebase initialized");
        }
    }

    private InputStream credentials() throws IOException {
        if (Files.exists(SECRET)) {
            return Files.newInputStream(SECRET);
        }
        return getClass().getClassLoader().getResourceAsStream("firebase-service-account.json");
    }
}
