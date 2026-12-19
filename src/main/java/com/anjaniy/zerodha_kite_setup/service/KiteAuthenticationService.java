package com.anjaniy.zerodha_kite_setup.service;

import com.anjaniy.zerodha_kite_setup.model.KiteSession;
import com.anjaniy.zerodha_kite_setup.repository.KiteSessionRepository;
import com.zerodhatech.kiteconnect.KiteConnect;
import com.zerodhatech.kiteconnect.kitehttp.exceptions.KiteException;
import com.zerodhatech.kiteconnect.kitehttp.exceptions.TokenException;
import com.zerodhatech.models.Profile;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;

import static com.anjaniy.zerodha_kite_setup.util.AppTheme.*;

@Service
@RequiredArgsConstructor
public class KiteAuthenticationService {

    private final KiteConnect kiteConnect;
    private final KiteSessionRepository kiteSessionRepository;
    private static final ZoneId INDIA_ZONE = ZoneId.of("Asia/Kolkata");

    @Transactional
    public void saveToken(String accessToken, String publicToken) {
        ZonedDateTime now = ZonedDateTime.now(INDIA_ZONE);
        // Kite access token expires at 6 AM
        // on the following calendar day.
        LocalDateTime expiresAt = now.toLocalDate().plusDays(1).atTime(6, 0);
        KiteSession kiteSession = new KiteSession();
        kiteSession.setAccessToken(accessToken);
        kiteSession.setPublicToken(publicToken);
        kiteSession.setCreatedAt(now.toLocalDateTime());
        kiteSession.setExpiresAt(expiresAt);
        kiteSessionRepository.save(kiteSession);
    }

    public boolean restoreSession() throws IOException, KiteException {
        Optional<KiteSession> savedSession = kiteSessionRepository.findTopByOrderByCreatedAtDesc();
        if (savedSession.isEmpty()) {
            return false;
        }
        KiteSession session = savedSession.get();
        kiteConnect.setAccessToken(session.getAccessToken());
        if (session.getPublicToken() != null) {
            kiteConnect.setPublicToken(session.getPublicToken());
        }
        try {
            Profile profile = kiteConnect.getProfile();
            displayAccountDetails(profile, kiteConnect.getMargins("equity"), true);
            return true;
        } catch (TokenException e) {
            // Saved session is no longer valid.
            kiteSessionRepository.deleteAll();
            return false;
        }
    }
}
