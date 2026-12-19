package com.anjaniy.zerodha_kite_setup.listener;

import com.anjaniy.zerodha_kite_setup.service.KiteAuthenticationService;
import com.zerodhatech.kiteconnect.KiteConnect;
import com.zerodhatech.kiteconnect.kitehttp.exceptions.KiteException;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.awt.*;
import java.io.IOException;
import java.net.URI;

import static com.anjaniy.zerodha_kite_setup.util.AppTheme.*;

@Component
@RequiredArgsConstructor
public class KiteStartupListener {

    private final KiteConnect kiteConnect;
    private final KiteAuthenticationService kiteAuthenticationService;

    @EventListener(ApplicationReadyEvent.class)
    public void initializeKiteLogin() throws IOException, KiteException {
        if(!kiteAuthenticationService.restoreSession()) {
            System.out.println(YELLOW + "\nNo valid Kite session found. Login required." + RESET);
            String loginUrl = kiteConnect.getLoginURL();
            System.out.println(CYAN + "\nOpen this URL in your browser and log in:\n" + RESET + loginUrl);
            if(Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(loginUrl));
            }
        }
    }

}
