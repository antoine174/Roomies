package com.rommies.exception;

public class ListerNotVerifiedException extends RuntimeException {
    public static final String ERROR_CODE = "LISTER_NOT_VERIFIED";
    public static final String DEFAULT_MESSAGE =
            "Please complete identity verification and wait for admin approval before creating listings.";

    public ListerNotVerifiedException() {
        super(DEFAULT_MESSAGE);
    }

    public ListerNotVerifiedException(String message) {
        super(message);
    }
}
