package com.retail.platform.featureflags;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.FORBIDDEN)
public class FeatureFlagDisabledException extends RuntimeException {
    private final String flagKey;

    public FeatureFlagDisabledException(String flagKey) {
        super("Feature flag is disabled for this tenant: " + flagKey);
        this.flagKey = flagKey;
    }

    public String getFlagKey() {
        return flagKey;
    }
}
