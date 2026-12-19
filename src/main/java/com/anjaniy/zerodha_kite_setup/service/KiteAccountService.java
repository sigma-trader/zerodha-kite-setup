package com.anjaniy.zerodha_kite_setup.service;

import com.zerodhatech.kiteconnect.KiteConnect;
import com.zerodhatech.kiteconnect.kitehttp.exceptions.KiteException;
import com.zerodhatech.models.Margin;
import com.zerodhatech.models.Profile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
@RequiredArgsConstructor
public class KiteAccountService {

    private final KiteConnect kiteConnect;

    public Profile getProfile() throws KiteException, IOException {
        return kiteConnect.getProfile();
    }

    public Margin getEquityMargins() throws KiteException, IOException {
        return kiteConnect.getMargins("equity");
    }
}
