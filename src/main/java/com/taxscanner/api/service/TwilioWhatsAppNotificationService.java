package com.taxscanner.api.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.util.Base64;

/**
 * Sends WhatsApp messages via Twilio's API — the same account the PHP
 * bot's `send_twilio_whatsapp_message` / `Curl::call_anthropic_receipt_scan`
 * infrastructure already uses (config/midas.php's twilio_account_id /
 * twilio_auth_token). Reuse those same credentials here via the
 * TWILIO_ACCOUNT_SID / TWILIO_AUTH_TOKEN env vars.
 *
 * When `app.twilio.enabled=false` (the default for local dev — see
 * application-dev.yml), messages are logged instead of sent, so you can
 * develop the OTP flow end-to-end without live Twilio credentials: watch
 * the application log for "[WHATSAPP-MOCK]" lines to get the OTP code.
 */
@Service
public class TwilioWhatsAppNotificationService implements WhatsAppNotificationService {

    private static final Logger log = LoggerFactory.getLogger(TwilioWhatsAppNotificationService.class);

    private final boolean enabled;
    private final String accountSid;
    private final String authToken;
    private final String whatsappFrom;
    private final RestClient restClient;

    public TwilioWhatsAppNotificationService(
        @Value("${app.twilio.enabled}") boolean enabled,
        @Value("${app.twilio.account-sid}") String accountSid,
        @Value("${app.twilio.auth-token}") String authToken,
        @Value("${app.twilio.whatsapp-from}") String whatsappFrom
    ) {
        this.enabled = enabled;
        this.accountSid = accountSid;
        this.authToken = authToken;
        this.whatsappFrom = whatsappFrom;
        this.restClient = RestClient.create("https://api.twilio.com");
    }

    @Override
    public void send(String phoneNumber, String message) {
        if (!enabled) {
            log.info("[WHATSAPP-MOCK] to={} message=\"{}\"", phoneNumber, message);
            return;
        }

        String credentials = Base64.getEncoder().encodeToString((accountSid + ":" + authToken).getBytes());

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("From", whatsappFrom);
        form.add("To", "whatsapp:+" + phoneNumber);
        form.add("Body", message);

        try {
            restClient.post()
                .uri("/2010-04-01/Accounts/{sid}/Messages.json", accountSid)
                .header(HttpHeaders.AUTHORIZATION, "Basic " + credentials)
                .contentType(org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) ->
                    log.error("Twilio send failed: HTTP {} for {}", res.getStatusCode(), phoneNumber))
                .toBodilessEntity();
        } catch (Exception ex) {
            // Never let a WhatsApp delivery failure break the request that
            // triggered it (OTP send / invite) — log and move on, same
            // fail-soft posture the PHP bot takes around Twilio calls.
            log.error("Twilio send threw an exception for {}: {}", phoneNumber, ex.getMessage());
        }
    }
}
