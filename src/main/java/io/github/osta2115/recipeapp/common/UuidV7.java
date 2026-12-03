package io.github.osta2115.recipeapp.common;

import java.security.SecureRandom;
import java.util.UUID;

 /**
 * Generator UUID w wersji 7 (RFC 9562): 48 bitów czasu w milisekundach + wersja + wariant + losowość.
 * <p>
 * Układ bitów:
 * <pre>
 * msb: [ unix_ts_ms: 48 ][ ver = 0111: 4 ][ rand_a: 12 ]
 * lsb: [ var = 10: 2 ][ rand_b: 62 ]
 * </pre>
 * UUID-y rosną wraz z czasem (dobra lokalność w indeksie B-tree). W obrębie tej samej milisekundy
 * kolejność jest losowa – ścisła monotoniczność (licznik w {@code rand_a}) nie jest potrzebna.
 */
public final class UuidV7 {

    private static final SecureRandom RANDOM = new SecureRandom();

    private static final long MAX_TIMESTAMP = (1L << 48) - 1;
    private static final long VERSION_7 = 0x7L << 12;
    private static final long RAND_A_MASK = 0xFFFL;
    private static final long VARIANT_MASK = 0x3FFF_FFFF_FFFF_FFFFL;
    private static final long VARIANT_RFC = 0x8000_0000_0000_0000L;

    private UuidV7() {
    }

    public static UUID generate() {
        return generate(System.currentTimeMillis());
    }

    static UUID generate(long epochMillis) {
        if (epochMillis < 0 || epochMillis > MAX_TIMESTAMP) {
            throw new IllegalArgumentException("Timestamp out of 48-bit range: " + epochMillis);
        }
        long msb = (epochMillis << 16) | VERSION_7 | (RANDOM.nextLong() & RAND_A_MASK);
        long lsb = (RANDOM.nextLong() & VARIANT_MASK) | VARIANT_RFC;
        return new UUID(msb, lsb);
    }
}
