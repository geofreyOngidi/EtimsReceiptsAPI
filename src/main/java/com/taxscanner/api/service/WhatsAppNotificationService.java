package com.taxscanner.api.service;

public interface WhatsAppNotificationService {

    /** Sends a plain WhatsApp text message to the given (254-prefixed, digits-only) phone number. */
    void send(String phoneNumber, String message);
}
