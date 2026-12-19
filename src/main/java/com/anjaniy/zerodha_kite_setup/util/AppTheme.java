package com.anjaniy.zerodha_kite_setup.util;

import com.zerodhatech.models.Margin;
import com.zerodhatech.models.Profile;

public class AppTheme {

    public static final String RESET = "\u001B[0m";
    public static final String BOLD = "\u001B[1m";
    public static final String CYAN = "\u001B[36m";
    public static final String GREEN = "\u001B[32m";
    public static final String GRAY = "\u001B[90m";
    public static final String RED = "\u001B[31m";
    public static final String CHARCOAL = "\u001B[40m";
    public static final String WHITE = "\u001B[97m";
    public static final String YELLOW = "\u001B[33m";

    public static void displayAccountDetails(Profile profile, Margin margin, boolean isSessionRestored) {

        if(isSessionRestored) {
            System.out.println(GREEN + BOLD + "\nEXISTING KITE SESSION RESTORED SUCCESSFULLY!" + RESET);
            System.out.println("Welcome back!, " + profile.userName);
        } else {
            System.out.println(GREEN + BOLD + "\nLOGIN SUCCESSFUL!" + RESET);
            System.out.println("Welcome, " + profile.userName);
        }
        String availableCash =
                margin.available != null && margin.available.cash != null
                        ? margin.available.cash
                        : "0";

        System.out.println(
                "\n  " + CHARCOAL + WHITE + BOLD + "  HORA-STACK  " +
                        RESET + GRAY + "  v1.0 • Trading Engine" + RESET
        );

        System.out.println(
                "  " + GRAY + "──────────────────────────────────────────" + RESET
        );

        System.out.println(
                "  " + GRAY + "Account  │ " + RESET + BOLD +
                        profile.userName + RESET
        );

        System.out.println(
                "  " + GRAY + "Broker   │ " + RESET + CYAN + BOLD +
                        profile.broker + RESET
        );

        System.out.println(
                "  " + GRAY + "Funds    │ " + RESET + GREEN + BOLD +
                        "INR " + availableCash + RESET + "\n"
        );
    }
}
