package com.budkabudka.smpcorebuild.model;

public enum ClaimStatus {
    SOFT,
    HARD;

    public static ClaimStatus fromDb(String value) {
        return ClaimStatus.valueOf(value);
    }
}
