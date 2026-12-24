public final class RetryBackoff {
    private RetryBackoff() {
    }

    public static long delayMillis(int attempt, long baseMillis) {
        return delayMillis(attempt, baseMillis, Long.MAX_VALUE);
    }

    public static long delayMillis(int attempt, long baseMillis, long maxMillis) {
        if (attempt < 0) {
            throw new IllegalArgumentException("attempt must be >= 0");
        }
        if (baseMillis <= 0 || maxMillis <= 0) {
            throw new IllegalArgumentException("baseMillis and maxMillis must be > 0");
        }
        int shift = Math.min(attempt, 30);
        long multiplier = 1L << shift;
        long raw = (baseMillis > Long.MAX_VALUE / multiplier) ? Long.MAX_VALUE : baseMillis * multiplier;
        return Math.min(raw, maxMillis);
    }

    public static void main(String[] args) {
        long baseMillis = 100L;
        long maxMillis = 3_000L;
        long[] expected = {100L, 200L, 400L, 800L, 1_600L, 3_000L, 3_000L};

        for (int attempt = 0; attempt < expected.length; attempt++) {
            long delay = delayMillis(attempt, baseMillis, maxMillis);
            System.out.printf("attempt=%d -> delay=%d ms%n", attempt, delay);
            assert delay == expected[attempt] : "unexpected delay at attempt=" + attempt + ": " + delay;
        }

        // Verify overflow guard for large attempt / baseMillis
        assert delayMillis(60, 100L, 5_000L) == 5_000L : "cap should apply on large attempt";
        assert delayMillis(2, Long.MAX_VALUE / 2, Long.MAX_VALUE) == Long.MAX_VALUE : "should guard overflow";

        try {
            delayMillis(-1, 100L, 1_000L);
            throw new AssertionError("expected IllegalArgumentException for negative attempt");
        } catch (IllegalArgumentException ignored) {
            // expected
        }

        System.out.println("All RetryBackoff assertions passed.");
    }
}
