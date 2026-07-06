package com.airline.ticketing.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Generates 6-character alphanumeric booking references (PNRs), e.g. {@code 7F3KQ2}.
 * Uniqueness is additionally guaranteed by a UNIQUE constraint on {@code booking.pnr};
 * the caller retries on the (astronomically rare) collision.
 */
@Component
public class PnrGenerator {

    // Crockford-style alphabet: no visually ambiguous chars (0/O, 1/I, etc.).
    private static final char[] ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final int LENGTH = 6;

    private final SecureRandom random = new SecureRandom();

    public String generate() {
        StringBuilder sb = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            sb.append(ALPHABET[random.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }
}
