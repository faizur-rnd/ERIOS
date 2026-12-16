package com.retail.platform.security;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Set;

/**
 * Security validation utilities for SSRF protection and safe relative redirect sanitization.
 */
public final class SecurityValidationUtils {

    private static final Set<String> BLOCKED_HOSTS = Set.of(
        "localhost",
        "127.0.0.1",
        "0.0.0.0",
        "::1",
        "metadata.google.internal",
        "169.254.169.254"
    );

    private SecurityValidationUtils() {
    }

    /**
     * Validates an external outbound URL against SSRF targets (loopback, site-local, link-local/metadata IPs, unsafe schemes).
     */
    public static URI validateSafeExternalUrl(String rawUrl, boolean requireHttps) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalArgumentException("URL must not be blank");
        }

        final URI uri;
        try {
            uri = new URI(rawUrl.trim());
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Malformed URL", e);
        }

        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
        if (requireHttps && !"https".equals(scheme)) {
            throw new IllegalArgumentException("HTTPS scheme is required");
        }
        if (!"https".equals(scheme) && !"http".equals(scheme)) {
            throw new IllegalArgumentException("Unsupported URL scheme: " + scheme);
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("URL host is required");
        }

        String normalizedHost = host.toLowerCase(Locale.ROOT);
        if (BLOCKED_HOSTS.contains(normalizedHost) || normalizedHost.endsWith(".local") || normalizedHost.endsWith(".internal")) {
            throw new SecurityException("Blocked internal or metadata host: " + normalizedHost);
        }

        try {
            InetAddress[] addresses = InetAddress.getAllByName(normalizedHost);
            for (InetAddress address : addresses) {
                if (isDisallowedAddress(address)) {
                    throw new SecurityException("Blocked non-public destination address for host: " + normalizedHost);
                }
            }
        } catch (UnknownHostException ignored) {
            // If hostname represents a literal IP that failed DNS or offline test host, verify literal IP patterns directly
            if (normalizedHost.startsWith("10.")
                || normalizedHost.startsWith("127.")
                || normalizedHost.startsWith("169.254.")
                || normalizedHost.startsWith("192.168.")) {
                throw new SecurityException("Blocked private or link-local IP address");
            }
        }

        return uri;
    }

    /**
     * Sanitizes an application-internal relative redirect target to prevent open redirects.
     */
    public static String sanitizeRelativeRedirect(String candidatePath, String fallbackPath) {
        String safeFallback = (fallbackPath != null && fallbackPath.startsWith("/") && !fallbackPath.startsWith("//"))
            ? fallbackPath
            : "/";
        if (candidatePath == null || candidatePath.isBlank()) {
            return safeFallback;
        }
        String trimmed = candidatePath.trim();
        if (!trimmed.startsWith("/") || trimmed.startsWith("//") || trimmed.startsWith("/\\") || trimmed.contains("\\")) {
            return safeFallback;
        }
        if (trimmed.contains("\r") || trimmed.contains("\n") || trimmed.indexOf('\0') >= 0) {
            return safeFallback;
        }
        return trimmed;
    }

    private static boolean isDisallowedAddress(InetAddress address) {
        return address.isAnyLocalAddress()
            || address.isLoopbackAddress()
            || address.isLinkLocalAddress()
            || address.isSiteLocalAddress()
            || address.isMulticastAddress();
    }
}
