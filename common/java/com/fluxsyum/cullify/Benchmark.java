package com.fluxsyum.cullify;

import java.util.Arrays;

/** Turns the camera once with Cullify off and once with it on, and compares frame times. */
public final class Benchmark {
    private static final long SETTLE = 6_000_000_000L;
    private static final long MEASURE = 10_000_000_000L;

    private final float startYaw;
    private final float[] frames = new float[200_000];
    private int count;
    private boolean withCullify;
    private long phaseStart;
    private long lastFrame;
    private double[] without;

    Benchmark(float startYaw) {
        this.startYaw = startYaw;
    }

    /** Called once per frame. Returns true when finished. */
    boolean frame(long now, Cullify.Host host) {
        if (phaseStart == 0) {
            phaseStart = lastFrame = now;
            Cullify.setBenchmarkOff(true);
            host.message(host.translate("cullify.benchmark.start"));
            return false;
        }
        long elapsed = now - phaseStart - SETTLE;
        if (elapsed > 0 && count < frames.length) frames[count++] = (now - lastFrame) / 1_000_000f;
        lastFrame = now;
        host.setYaw(startYaw + 360f * Math.max(0L, elapsed) / MEASURE);
        if (elapsed < MEASURE) return false;

        double[] result = summary();
        if (!withCullify) {
            without = result;
            withCullify = true;
            count = 0;
            phaseStart = now;
            Cullify.setBenchmarkOff(false);
            return false;
        }
        host.message(host.translate("cullify.benchmark.off", fps(without[0]), fps(without[1])));
        host.message(host.translate("cullify.benchmark.on", fps(result[0]), fps(result[1])));
        host.message(host.translate("cullify.benchmark.gain",
                String.format("%+.1f%%", (without[0] / result[0] - 1) * 100)));
        return true;
    }

    /** Average frame time and average of the slowest 1%. */
    private double[] summary() {
        if (count == 0) return new double[] {1, 1};
        float[] sorted = Arrays.copyOf(frames, count);
        Arrays.sort(sorted);
        double total = 0;
        for (float f : sorted) total += f;
        int slow = Math.max(1, count / 100);
        double worst = 0;
        for (int i = count - slow; i < count; i++) worst += sorted[i];
        return new double[] {total / count, worst / slow};
    }

    private static String fps(double millis) {
        return String.valueOf(Math.round(1000 / millis));
    }
}
