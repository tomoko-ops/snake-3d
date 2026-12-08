package snake3d.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Pure Java procedural PCM audio synthesizer for crisp game feedback without external asset files.
 */
public class SoundEngine implements AutoCloseable {
    private static final float SAMPLE_RATE = 44100.0f;
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    private final ExecutorService executor;
    private volatile boolean muted = false;
    private volatile boolean available = true;

    public SoundEngine() {
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "snake3d-audio");
            t.setDaemon(true);
            return t;
        });
    }

    public boolean isMuted() {
        return muted;
    }

    public void toggleMute() {
        muted = !muted;
    }

    public void playStart() {
        playToneSequence(new double[]{392.0, 523.25, 659.25}, 0.065, 0.20);
    }

    public void playTurn() {
        playToneSequence(new double[]{210.0}, 0.028, 0.055);
    }

    public void playEat(int combo) {
        double base = 440.0 * Math.pow(1.06, Math.max(0, combo - 1));
        playToneSequence(new double[]{base, base * 1.25}, 0.065, 0.22);
    }

    public void playBonus() {
        playToneSequence(new double[]{587.33, 739.99, 880.0, 1174.66}, 0.070, 0.24);
    }

    public void playGameOver() {
        playToneSequence(new double[]{330.0, 261.63, 196.0, 130.81}, 0.12, 0.25);
    }

    private void playToneSequence(double[] freqs, double noteSeconds, double volume) {
        if (muted || !available || executor.isShutdown()) {
            return;
        }
        executor.execute(() -> {
            try {
                int samplesPerNote = (int) (SAMPLE_RATE * noteSeconds);
                int totalSamples = samplesPerNote * freqs.length;
                byte[] pcm = new byte[totalSamples * 2];

                double phase = 0.0;
                for (int n = 0; n < freqs.length; n++) {
                    double freq = freqs[n];
                    for (int i = 0; i < samplesPerNote; i++) {
                        double t = (double) i / samplesPerNote;
                        double attack = Math.min(1.0, t / 0.10);
                        double release = Math.pow(1.0 - t, 1.4);
                        double env = attack * release;

                        phase += (2.0 * Math.PI * freq) / SAMPLE_RATE;
                        double sample = (Math.sin(phase) * 0.78 + Math.sin(phase * 2.0) * 0.22) * env * volume;
                        short s = (short) Math.max(-32767, Math.min(32767, sample * 32767.0));

                        int idx = (n * samplesPerNote + i) * 2;
                        pcm[idx] = (byte) (s & 0xFF);
                        pcm[idx + 1] = (byte) ((s >> 8) & 0xFF);
                    }
                }

                try (SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT)) {
                    line.open(FORMAT, Math.max(4096, pcm.length));
                    line.start();
                    line.write(pcm, 0, pcm.length);
                    line.drain();
                }
            } catch (Throwable ignored) {
                // Gracefully degrade to silent mode if audio device is missing/busy
                available = false;
            }
        });
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
