package com.anjaniy.zerodha_kite_setup.controller;

import com.anjaniy.zerodha_kite_setup.service.KiteAuthenticationService;
import com.zerodhatech.kiteconnect.KiteConnect;
import com.zerodhatech.kiteconnect.kitehttp.exceptions.KiteException;
import com.zerodhatech.models.Profile;
import com.zerodhatech.models.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static com.anjaniy.zerodha_kite_setup.util.AppTheme.displayAccountDetails;

@RestController
@RequestMapping("/api/kite")
@RequiredArgsConstructor
public class KiteController {

    private final KiteConnect kiteConnect;
    private final KiteAuthenticationService kiteAuthenticationService;

    @Value("${kite.api.secret}")
    private String apiSecret;

    @GetMapping("/callback")
    public Profile callback(@RequestParam("request_token") String requestToken) throws Exception, KiteException {
        User user = kiteConnect.generateSession(requestToken, apiSecret);
        kiteConnect.setAccessToken(user.accessToken);
        kiteConnect.setPublicToken(user.publicToken);
        kiteAuthenticationService.saveToken(user.accessToken, user.publicToken);
        displayAccountDetails(kiteConnect.getProfile(), kiteConnect.getMargins("equity"), false);
        return kiteConnect.getProfile();
    }

}
