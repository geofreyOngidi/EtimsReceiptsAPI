package com.taxscanner.api.exception;

import org.springframework.http.HttpStatus;

/** For "the request was well-formed but KRA/ID verification failed" — mirrors the WhatsApp bot's "❌ {error}" replies. */
public class UnprocessableEntityException extends ApiException {
    public UnprocessableEntityException(String errorCode, String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, errorCode, message);
    }
}
