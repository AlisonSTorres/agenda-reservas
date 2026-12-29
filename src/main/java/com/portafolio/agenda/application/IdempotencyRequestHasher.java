package com.portafolio.agenda.application;

import com.portafolio.agenda.application.command.CreateBookingCommand;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class IdempotencyRequestHasher {

    private IdempotencyRequestHasher() {
    }

    public static String hash(CreateBookingCommand command) {
        String canonicalRequest = String.join("|",
                String.valueOf(command.serviceId()),
                String.valueOf(command.customerName()),
                String.valueOf(command.customerContact()),
                String.valueOf(command.startsAt())
        );
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonicalRequest.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(64);
            for (byte value : digest) {
                result.append(String.format("%02x", value));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible", exception);
        }
    }
}
