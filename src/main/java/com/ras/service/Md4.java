package com.ras.service;

import java.util.Arrays;

/**
 * Minimal MD4 (RFC 1320), used only to build NT-Password hashes.
 *
 * <p>The JDK does not register MD4 as a public {@code MessageDigest}, and
 * pulling in a full crypto provider for one legacy hash is not worth it.
 * MD4 is cryptographically broken; it is implemented here strictly because
 * MS-CHAP is defined on top of it.</p>
 */
final class Md4 {

    private Md4() {
    }

    static byte[] digest(byte[] input) {
        int[] state = {0x67452301, 0xefcdab89, 0x98badcfe, 0x10325476};

        // Padding: 0x80, zeros, then the 64-bit little-endian bit length, to a multiple of 64 bytes.
        int paddedLength = ((input.length + 8) / 64 + 1) * 64;
        byte[] message = Arrays.copyOf(input, paddedLength);
        message[input.length] = (byte) 0x80;
        long bitLength = (long) input.length * 8;
        for (int i = 0; i < 8; i++) {
            message[paddedLength - 8 + i] = (byte) (bitLength >>> (8 * i));
        }

        int[] x = new int[16];
        for (int offset = 0; offset < paddedLength; offset += 64) {
            for (int i = 0; i < 16; i++) {
                int p = offset + i * 4;
                x[i] = (message[p] & 0xff) | (message[p + 1] & 0xff) << 8
                        | (message[p + 2] & 0xff) << 16 | (message[p + 3] & 0xff) << 24;
            }
            int a = state[0];
            int b = state[1];
            int c = state[2];
            int d = state[3];

            // Each step computes the new "a" then rotates the roles (a,b,c,d) -> (d,new,b,c),
            // which is equivalent to the RFC's [abcd k s], [dabc k s], ... notation.
            int[] r1Shift = {3, 7, 11, 19};
            for (int i = 0; i < 16; i++) {
                int t = Integer.rotateLeft(a + ((b & c) | (~b & d)) + x[i], r1Shift[i % 4]);
                a = d; d = c; c = b; b = t;
            }
            int[] r2Order = {0, 4, 8, 12, 1, 5, 9, 13, 2, 6, 10, 14, 3, 7, 11, 15};
            int[] r2Shift = {3, 5, 9, 13};
            for (int i = 0; i < 16; i++) {
                int t = Integer.rotateLeft(a + ((b & c) | (b & d) | (c & d)) + x[r2Order[i]] + 0x5A827999, r2Shift[i % 4]);
                a = d; d = c; c = b; b = t;
            }
            int[] r3Order = {0, 8, 4, 12, 2, 10, 6, 14, 1, 9, 5, 13, 3, 11, 7, 15};
            int[] r3Shift = {3, 9, 11, 15};
            for (int i = 0; i < 16; i++) {
                int t = Integer.rotateLeft(a + (b ^ c ^ d) + x[r3Order[i]] + 0x6ED9EBA1, r3Shift[i % 4]);
                a = d; d = c; c = b; b = t;
            }
            state[0] += a;
            state[1] += b;
            state[2] += c;
            state[3] += d;
        }

        byte[] out = new byte[16];
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                out[i * 4 + j] = (byte) (state[i] >>> (8 * j));
            }
        }
        return out;
    }
}
