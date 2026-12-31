package org.rocstreaming.roctoolkit.examples;

import org.rocstreaming.roctoolkit.*;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;

/**
 * Basic receiver example.
 *
 * This example creates a receiver and binds it to local ports.
 * Then it reads audio samples and plays them through system audio.
 *
 * Run:
 *   ./gradlew :examples:runReceiver
 *
 * To send a test stream with roc-send:
 *   roc-send -vv -s rtp+rs8m:127.0.0.1:10001 -r rs8m:127.0.0.1:10002 -c rtcp:127.0.0.1:10003 -i ./file.wav
 */
public class Receiver {

    private static final String BIND_IP = "0.0.0.0";
    private static final int SOURCE_PORT = 10001;
    private static final int REPAIR_PORT = 10002;
    private static final int CONTROL_PORT = 10003;

    private static final int SAMPLE_RATE = 44100;
    private static final int BUFFER_SIZE = 320;

    private static byte[] toPcm16(float[] samples) {
        byte[] bytes = new byte[samples.length * 2];
        for (int i = 0; i < samples.length; i++) {
            float value = Math.max(-1f, Math.min(1f, samples[i]));
            short pcm = (short) (value * Short.MAX_VALUE);
            bytes[i * 2] = (byte) (pcm & 0xff);
            bytes[i * 2 + 1] = (byte) ((pcm >> 8) & 0xff);
        }
        return bytes;
    }

    public static void main(String[] args) throws Exception {
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 2, true, false);
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);

        try (RocContext context = new RocContext();
                SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {

            line.open(format);
            line.start();

            RocReceiverConfig config = RocReceiverConfig.builder()
                    .frameEncoding(
                            MediaEncoding.builder()
                                    .rate(SAMPLE_RATE)
                                    .format(Format.PCM_FLOAT32)
                                    .channels(ChannelLayout.STEREO)
                                    .build())
                    .clockSource(ClockSource.INTERNAL)
                    .build();

            try (RocReceiver receiver = new RocReceiver(context, config)) {
                receiver.bind(
                        Slot.DEFAULT,
                        Interface.AUDIO_SOURCE,
                        new Endpoint(String.format("rtp+rs8m://%s:%d", BIND_IP, SOURCE_PORT)));
                receiver.bind(
                        Slot.DEFAULT,
                        Interface.AUDIO_REPAIR,
                        new Endpoint(String.format("rs8m://%s:%d", BIND_IP, REPAIR_PORT)));
                receiver.bind(
                        Slot.DEFAULT,
                        Interface.AUDIO_CONTROL,
                        new Endpoint(String.format("rtcp://%s:%d", BIND_IP, CONTROL_PORT)));

                System.out.println("Receiver started. Press Ctrl+C to stop.");
                float[] samples = new float[BUFFER_SIZE];
                while (!Thread.currentThread().isInterrupted()) {
                    receiver.read(samples);
                    byte[] bytes = toPcm16(samples);
                    line.write(bytes, 0, bytes.length);
                }
            } finally {
                line.drain();
                line.stop();
            }
        }
    }
}
