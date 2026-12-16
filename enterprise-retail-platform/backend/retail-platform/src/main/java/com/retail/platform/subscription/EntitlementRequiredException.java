package com.retail.platform.subscription;

public class EntitlementRequiredException extends RuntimeException {

    private final String featureCode;

    public EntitlementRequiredException(String featureCode, String message) {
        super(message);
        this.featureCode = featureCode;
    }

    public String getFeatureCode() {
        return featureCode;
    }
}
