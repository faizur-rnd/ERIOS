package com.retail.platform.config;

import com.nimbusds.jose.JOSEException;
import com.retail.platform.identity.User;
import com.retail.platform.identity.UserRepository;
import com.retail.platform.tenancy.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.HtmlUtils;
import com.retail.platform.tenancy.Tenant;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
@Slf4j
public class CorporatePublicController {

    private final UserRepository userRepository;

    @Value("${recaptcha.site.key:6LeIxAcTAAAAAJcZVRqyHh71UMIEGNQ_MXjiZKhI}")
    private String recaptchaSiteKey;

    @Value("${recaptcha.secret.key:6LeIxAcTAAAAAGG-vFI1TnRWxMZNFu0JWe3Er9i}")
    private String recaptchaSecretKey;

    @Value("${email.from.address:noreply@retail-platform.local}")
    private String fromAddress;

    @Value("${sendgrid.api.url:https://api.sendgrid.com/v3}")
    private String sendgridApiUrl;

    // ============================================================================
    // Contact Form Endpoint
    // ============================================================================

    @PostMapping("/contact")
    public ResponseEntity<Map<String, Object>> submitContactForm(
            @RequestBody Map<String, Object> request,
            HttpServletRequest httpRequest,
            RedirectAttributes redirectAttributes) {

        Map<String, Object> response = new LinkedHashMap<>();

        // Verify reCAPTCHA
        if (!verifyRecaptcha(request)) {
            response.put("success", false);
            response.put("error", "reCAPTCHA verification failed");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        // Extract form data
        String fullName = HtmlUtils.htmlEscape(request.getOrDefault("fullName", "").toString());
        String email = HtmlUtils.htmlEscape(request.getOrDefault("email", "").toString());
        String phone = request.getOrDefault("phone", "").toString();
        String subject = HtmlUtils.htmlEscape(request.getOrDefault("subject", "General Inquiry").toString());
        String message = HtmlUtils.htmlEscape(request.getOrDefault("message", "").toString());

        // Validate required fields
        if (fullName.isEmpty() || email.isEmpty() || message.isEmpty()) {
            response.put("success", false);
            response.put("error", "All required fields must be filled");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        // Get tenant and store context from headers
        String tenantCode = Optional.ofNullable(httpRequest.getHeader("X-Tenant-Code")).orElse("");
        String storeCode = Optional.ofNullable(httpRequest.getHeader("X-Store-ID")).orElse("");

        // Find or create user context
        User user = userRepository.findByEmail(email)
                .orElseGet(() -> {
                    User newUser = new User();
                    newUser.setExternalId(UUID.randomUUID().toString());
                    newUser.setEmail(email);
                    newUser.setFirstName(fullName);
                    newUser.setTenant(new Tenant());
                    newUser.setStatus("ACTIVE");
                    return userRepository.save(newUser);
                });

        // Set tenant context for RLS
        if (user.getTenant() != null) {
            TenantContext.setCurrentTenantId(user.getTenant().getId().toString());
            TenantContext.setCurrentUserId(user.getId().toString());
        }

        // Log the inquiry
        log.info("Contact form submission from {} ({}) - tenant: {}, store: {}",
                email, fullName, tenantCode, storeCode);

        // In a full implementation, this would send an email via SendGrid/Resend
        // For now, we log and return success
        response.put("success", true);
        response.put("referenceId", UUID.randomUUID().toString());
        response.put("message", "Your inquiry has been received. We will respond within 24 hours.");
        response.put("type", "contact");

        return ResponseEntity.ok(response);
    }

    // ============================================================================
    // Demo Request Endpoint
    // ============================================================================

    @PostMapping("/demo-request")
    public ResponseEntity<Map<String, Object>> submitDemoRequest(
            @RequestBody Map<String, Object> request,
            HttpServletRequest httpRequest) {

        Map<String, Object> response = new LinkedHashMap<>();

        // Verify reCAPTCHA
        if (!verifyRecaptcha(request)) {
            response.put("success", false);
            response.put("error", "reCAPTCHA verification failed");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        // Extract form data
        String firstName = HtmlUtils.htmlEscape(request.getOrDefault("firstName", "").toString());
        String lastName = HtmlUtils.htmlEscape(request.getOrDefault("lastName", "").toString());
        String email = HtmlUtils.htmlEscape(request.getOrDefault("email", "").toString());
        String company = HtmlUtils.htmlEscape(request.getOrDefault("company", "").toString());
        String role = HtmlUtils.htmlEscape(request.getOrDefault("role", "").toString());
        String industry = HtmlUtils.htmlEscape(request.getOrDefault("industry", "").toString());
        String employees = request.getOrDefault("employees", "").toString();
        String timeline = HtmlUtils.htmlEscape(request.getOrDefault("timeline", "").toString());
        String useCase = HtmlUtils.htmlEscape(request.getOrDefault("useCase", "").toString());

        // Validate required fields
        if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty()
                || company.isEmpty() || role.isEmpty() || industry.isEmpty()
                || timeline.isEmpty() || useCase.isEmpty()) {
            response.put("success", false);
            response.put("error", "All required fields must be filled");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        // Get tenant and store context from headers
        String tenantCode = Optional.ofNullable(httpRequest.getHeader("X-Tenant-Code")).orElse("");
        String storeCode = Optional.ofNullable(httpRequest.getHeader("X-Store-ID")).orElse("");

        // Find or create user context
        User user = userRepository.findByEmail(email)
                .orElseGet(() -> {
                    User newUser = new User();
                    newUser.setExternalId(UUID.randomUUID().toString());
                    newUser.setEmail(email);
                    newUser.setFirstName(firstName);
                    newUser.setLastName(lastName);
                    newUser.setTenant(new Tenant());
                    newUser.setStatus("ACTIVE");
                    return userRepository.save(newUser);
                });

        // Set tenant context for RLS
        if (user.getTenant() != null) {
            TenantContext.setCurrentTenantId(user.getTenant().getId().toString());
            TenantContext.setCurrentUserId(user.getId().toString());
        }

        // Log the demo request
        log.info("Demo request from {} ({}) - company: {}, industry: {}",
                email, firstName + " " + lastName, company, industry);

        // In a full implementation, this would send an email via SendGrid/Resend
        // For now, we log and return success
        response.put("success", true);
        response.put("referenceId", UUID.randomUUID().toString());
        response.put("message", "Your demo request has been received. A sales representative will contact you within 48 hours.");
        response.put("type", "demo-request");

        return ResponseEntity.ok(response);
    }

    // ============================================================================
    // Newsletter Subscription Endpoint
    // ============================================================================

    @PostMapping("/newsletter")
    public ResponseEntity<Map<String, Object>> subscribeNewsletter(
            @RequestBody Map<String, Object> request,
            HttpServletRequest httpRequest) {

        Map<String, Object> response = new LinkedHashMap<>();

        // Verify reCAPTCHA
        if (!verifyRecaptcha(request)) {
            response.put("success", false);
            response.put("error", "reCAPTCHA verification failed");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        // Extract form data
        String email = HtmlUtils.htmlEscape(request.getOrDefault("email", "").toString());
        String preferences = request.getOrDefault("preferences", "").toString();

        // Validate required fields
        if (email.isEmpty()) {
            response.put("success", false);
            response.put("error", "Email is required");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        // Validate email format
        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            response.put("success", false);
            response.put("error", "Invalid email format");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        // Get tenant and store context from headers
        String tenantCode = Optional.ofNullable(httpRequest.getHeader("X-Tenant-Code")).orElse("");
        String storeCode = Optional.ofNullable(httpRequest.getHeader("X-Store-ID")).orElse("");

        // Find or create user context
        User user = userRepository.findByEmail(email)
                .orElseGet(() -> {
                    User newUser = new User();
                    newUser.setExternalId(UUID.randomUUID().toString());
                    newUser.setEmail(email);
                    newUser.setFirstName("Newsletter");
                    newUser.setLastName("Subscriber");
                    newUser.setTenant(new Tenant());
                    newUser.setStatus("ACTIVE");
                    return userRepository.save(newUser);
                });

        // Set tenant context for RLS
        if (user.getTenant() != null) {
            TenantContext.setCurrentTenantId(user.getTenant().getId().toString());
            TenantContext.setCurrentUserId(user.getId().toString());
        }

        // Log the newsletter subscription
        log.info("Newsletter subscription from {}", email);

        // In a full implementation, this would send a welcome email via SendGrid/Resend
        // For now, we log and return success
        response.put("success", true);
        response.put("referenceId", UUID.randomUUID().toString());
        response.put("message", "You have been successfully subscribed to our newsletter.");
        response.put("type", "newsletter");

        return ResponseEntity.ok(response);
    }

    // ============================================================================
    // reCAPTCHA Verification
    // ============================================================================

    private boolean verifyRecaptcha(Map<String, Object> request) {
        // Extract reCAPTCHA token from request
        Object recaptchaTokenObj = request.get("recaptchaToken");
        if (recaptchaTokenObj == null || !(recaptchaTokenObj instanceof String)) {
            log.warn("reCAPTCHA token missing from request");
            return false;
        }

        String recaptchaToken = (String) recaptchaTokenObj;

        if (recaptchaToken.isEmpty() || recaptchaSiteKey.isEmpty() || recaptchaSecretKey.isEmpty()) {
            // In production, reCAPTCHA must be verified. If keys are not configured,
            // we log and return false (or could allow in dev mode)
            log.warn("reCAPTCHA not configured - token received: {}",
                    recaptchaToken != null ? "yes" : "no");
            return false;
        }

        try {
            // Verify reCAPTCHA with Google
            String verifyUrl = "https://www.google.com/recaptcha/api/siteverify";
            Map<String, String> payload = new HashMap<>();
            payload.put("secret", recaptchaSecretKey);
            payload.put("response", recaptchaToken);

            // Build HTTP connection to verify
            java.net.URL url = new java.net.URL(verifyUrl);
            java.net.HttpURLConnection connection = (java.net.HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

            StringBuilder postData = new StringBuilder();
            for (Map.Entry<String, String> param : payload.entrySet()) {
                if (postData.length() != 0) postData.append('&');
                postData.append(java.net.URLEncoder.encode(param.getKey(), StandardCharsets.UTF_8));
                postData.append('=');
                postData.append(java.net.URLEncoder.encode(param.getValue(), StandardCharsets.UTF_8));
            }

            try (java.io.OutputStream os = connection.getOutputStream()) {
                byte[] input = postData.toString().getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = connection.getResponseCode();
            if (responseCode != 200) {
                log.warn("reCAPTCHA verification returned HTTP {}", responseCode);
                return false;
            }

            // Parse response
            try (java.util.Scanner scanner = new java.util.Scanner(connection.getInputStream()).useDelimiter("\\A")) {
                String body = scanner.next();
                // Parse JSON response manually (no Jackson dependency in this class)
                boolean success = parseRecaptchaResponse(body, "success");
                double score = parseRecaptchaDouble(body, "score");

                // Check results
                if (!success) {
                    log.warn("reCAPTCHA verification failed: success=false");
                    return false;
                }

                // Optional: check score threshold (0.0 to 1.0, >0.5 is good)
                if (score < 0.5) {
                    log.warn("reCAPTCHA score too low: {}", score);
                    return false;
                }

                return true;
            }

        } catch (Exception e) {
            log.error("reCAPTCHA verification error: ", e);
            return false;
        }
    }

    private boolean parseRecaptchaResponse(String json, String key) {
        // Simple JSON parsing for reCAPTCHA response
        // Looks for "key": value pattern
        String searchPattern = "\"" + key + "\":";
        int idx = json.indexOf(searchPattern);
        if (idx < 0) return false;
        int start = idx + searchPattern.length();
        // Skip whitespace
        while (start < json.length() && (json.charAt(start) == ' ' || json.charAt(start) == '\n' || json.charAt(start) == '\r'))
            start++;
        // Parse boolean
        if (json.charAt(start) == 't') return json.regionMatches(start, "true", 0, 4);
        if (json.charAt(start) == 'f') return json.regionMatches(start, "false", 0, 5);
        return false;
    }

    private double parseRecaptchaDouble(String json, String key) {
        String searchPattern = "\"" + key + "\":";
        int idx = json.indexOf(searchPattern);
        if (idx < 0) return 0.0;
        int start = idx + searchPattern.length();
        while (start < json.length() && (json.charAt(start) == ' ' || json.charAt(start) == '\n' || json.charAt(start) == '\r'))
            start++;
        int end = start;
        while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}' && json.charAt(end) != ']')
            end++;
        try {
            return Double.parseDouble(json.substring(start, end));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    // ============================================================================
    // Health Check Endpoint
    // ============================================================================

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "ok");
        response.put("timestamp", Instant.now().toString());
        response.put("services", Map.of(
                "auth", "operational",
                "authorization", "operational",
                "store-context", "operational"
        ));
        return ResponseEntity.ok(response);
    }
}