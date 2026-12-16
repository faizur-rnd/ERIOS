package com.retail.platform.subscription;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Enforces that the active tenant has an active, non-expired commercial entitlement
 * for the specified feature code before allowing the annotated method or class to execute.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresEntitlement {
    String value();
}
