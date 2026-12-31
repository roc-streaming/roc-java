package org.rocstreaming.roctoolkit.examples;

import org.rocstreaming.roctoolkit.*;

/**
 * Basic sender example.
 *
 * This example creates a sender and connects it to a receiver.
 * Then it generates a 10-second sine wave and writes it to the sender.
 *
 * Run:
 *   ./gradlew :examples:runSender
 *
 * To receive the stream with roc-recv:
 *   roc-recv -vv -s rtp+rs8m::10001 -r rs8m::10002 -c rtcp::10003
 */
public class SenderSineWave {

    private static final String RECEIVER_IP = "127.0.0.1";
    private static final int RECEIVER_SOURCE_PORT = 10001;
    private static final int RECEIVER_REPAIR_PORT = 10002;
    private static final int RECEIVER_CONTROL_PORT = 10003;

    private static final int SAMPLE_RATE = 44100;
    private static final int SINE_RATE = 440;
    private static final int SINE_SECONDS = 10;
    private static final int BUFFER_SIZE = 100;

    private static float[] sineWave(int batchNumber) {
        float[] samples = new float[BUFFER_SIZE];
        double t = batchNumber * (BUFFER_SIZE / 2.0);
        for (int i = 0; i < BUFFER_SIZE / 2; i++) {
            float s = (float) (Math.sin(2 * Math.PI * SINE_RATE / SAMPLE_RATE * t) * 0.1);
            samples[i * 2] = s;
            samples[i * 2 + 1] = -s;
            t += 1;
        }
        return samples;
    }

    public static void main(String[] args) throws Exception {
        try (RocContext context = new RocContext()) {
            RocSenderConfig config = RocSenderConfig.builder()
                    .frameEncoding(
                            MediaEncoding.builder()
                                    .rate(SAMPLE_RATE)
                                    .format(Format.PCM_FLOAT32)
                                    .channels(ChannelLayout.STEREO)
                                    .build())
                    .packetEncoding(PacketEncoding.AVP_L16_STEREO)
                    .fecEncoding(FecEncoding.RS8M)
                    .clockSource(ClockSource.INTERNAL)
                    .build();

            try (RocSender sender = new RocSender(context, config)) {
                sender.connect(
                        Slot.DEFAULT,
                        Interface.AUDIO_SOURCE,
                        new Endpoint(String.format("rtp+rs8m://%s:%d", RECEIVER_IP, RECEIVER_SOURCE_PORT)));
                sender.connect(
                        Slot.DEFAULT,
                        Interface.AUDIO_REPAIR,
                        new Endpoint(String.format("rs8m://%s:%d", RECEIVER_IP, RECEIVER_REPAIR_PORT)));
                sender.connect(
                        Slot.DEFAULT,
                        Interface.AUDIO_CONTROL,
                        new Endpoint(String.format("rtcp://%s:%d", RECEIVER_IP, RECEIVER_CONTROL_PORT)));

                int totalSamples = SAMPLE_RATE * SINE_SECONDS;
                for (int i = 0; i < totalSamples / (BUFFER_SIZE / 2); i++) {
                    sender.write(sineWave(i));
                }
            }
        }
    }
}
