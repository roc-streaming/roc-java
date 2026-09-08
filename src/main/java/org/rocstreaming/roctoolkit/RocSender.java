package org.rocstreaming.roctoolkit;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Sender peer.
 * <p>
 * Sender gets an audio stream from the user, encodes it into network packets, and transmits them
 * to a remote receiver.
 * <p>
 * <b>Context</b>
 * <p>
 * Sender is automatically attached to a context when opened and detached from it when closed.
 * The user should not close the context until the sender is closed.
 * <p>
 * Sender work consists of two parts: stream encoding and packet transmission. The encoding part
 * is performed in the sender itself, and the transmission part is performed in the context
 * network worker threads.
 * <p>
 * <b>Life cycle</b>
 * <p>
 * <ul>
 *   <li>A sender is created using {@link RocSender()}.</li>
 *   <li>Optionally, the sender parameters may be fine-tuned using
 *       {@link RocSender#configure()}.</li>
 *   <li>The sender either binds local endpoints using roc_sender_bind(), allowing receivers
 *       connecting to them, or itself connects to remote receiver endpoints using
 *       {@link RocSender#connect()}. What approach to use is up to the user.</li>
 *   <li>The audio stream is iteratively written to the sender using {@link RocSender#write()}.
 *       The sender encodes the stream into packets and send to connected receiver(s).</li>
 *   <li>The sender is destroyed using {@link RocSender#close()}.</li>
 * </ul>
 * <p>
 * <b>Slots, interfaces, and endpoints</b>
 * <p>
 * Sender has one or multiple <b>slots</b>, which may be independently bound or connected. Slots
 * may be used to connect sender to multiple receivers. Slots are numbered from zero and are
 * created automatically. In simple cases just use {@code ROC_SLOT_DEFAULT}.
 * <p>
 * Each slot has its own set of <em>interfaces</em>, one per each type defined in
 * {@link Interface}. The interface defines the type of the communication with the remote peer
 * and the set of the protocols supported by it.
 * <p>
 * Supported actions with the interface:
 * <p>
 * <ul>
 *   <li>Call roc_sender_bind() to bind the interface to a local {@link Endpoint}. In this case
 *       the sender accepts connections from receivers and sends media stream to all connected
 *       receivers.</li>
 *   <li>Call {@link RocSender#connect()} to connect the interface to a remote {@link Endpoint}.
 *       In this case the sender initiates connection to the receiver and starts sending media
 *       stream to it.</li>
 * </ul>
 * <p>
 * Supported interface configurations:
 * <p>
 * <ul>
 *   <li>Connect {@link Interface#CONSOLIDATED} to a remote endpoint (e.g. be an RTSP
 *       client).</li>
 *   <li>Bind {@link Interface#CONSOLIDATED} to a local endpoint (e.g. be an RTSP server).</li>
 *   <li>Connect {@link Interface#AUDIO_SOURCE}, {@link Interface#AUDIO_REPAIR} (optionally, for
 *       FEC), and {@link Interface#AUDIO_CONTROL} (optionally, for control messages) to remote
 *       endpoints (e.g. be an RTP/FECFRAME/RTCP sender).</li>
 * </ul>
 * <p>
 * Slots can be removed using {@link RocSender#unlink()}. Removing a slot also removes all its
 * interfaces and terminates all associated connections.
 * <p>
 * Slots can be added and removed at any time on fly and from any thread. It is safe to do it
 * from another thread concurrently with writing frames. Operations with slots won't block
 * concurrent writes.
 * <p>
 * <b>FEC schemes</b>
 * <p>
 * If {@link Interface#CONSOLIDATED} is used, it automatically creates all necessary transport
 * interfaces and the user should not bother about them.
 * <p>
 * Otherwise, the user should manually configure {@link Interface#AUDIO_SOURCE} and
 * {@link Interface#AUDIO_REPAIR} interfaces:
 * <p>
 * <ul>
 *   <li>If FEC is disabled ( {@link FecEncoding#DISABLE} ), only {@link Interface#AUDIO_SOURCE}
 *       should be configured. It will be used to transmit audio packets.</li>
 *   <li>If FEC is enabled, both {@link Interface#AUDIO_SOURCE} and
 *       {@link Interface#AUDIO_REPAIR} interfaces should be configured. The second interface
 *       will be used to transmit redundant repair data.</li>
 * </ul>
 * <p>
 * The protocols for the two interfaces should correspond to each other and to the FEC scheme.
 * For example, if {@link FecEncoding#RS8M} is used, the protocols should be
 * {@link Protocol#RTP_RS8M_SOURCE} and {@link Protocol#RS8M_REPAIR}.
 * <p>
 * <b>Transcoding</b>
 * <p>
 * If encoding of sender frames and network packets are different, sender automatically performs
 * all necessary transcoding.
 * <p>
 * <b>Latency tuning and bounding</b>
 * <p>
 * Usually latency tuning and bounding is done on receiver side, but it's possible to disable it
 * on receiver and enable on sender. It is useful if receiver is does not support it or does not
 * have enough CPU to do it with good quality. This feature requires use of {@link Protocol#RTCP}
 * to deliver necessary latency metrics from receiver to sender.
 * <p>
 * If latency tuning is enabled (which is by default disabled on sender), sender monitors latency
 * and adjusts connection clock to keep latency close to the target value. The user can configure
 * how the latency is measured, how smooth is the tuning, and the target value.
 * <p>
 * If latency bounding is enabled (which is also by default disabled on sender), sender also
 * ensures that latency lies within allowed boundaries, and restarts connection otherwise. The
 * user can configure those boundaries.
 * <p>
 * To adjust connection clock, sender uses resampling with a scaling factor slightly above or
 * below 1.0. Since resampling may be a quite time-consuming operation, the user can choose
 * between several resampler backends and profiles providing different compromises between CPU
 * consumption, quality, and precision.
 * <p>
 * <b>Clock source</b>
 * <p>
 * Sender should encode samples at a constant rate that is configured when the sender is created.
 * There are two ways to accomplish this:
 * <p>
 * <ul>
 *   <li>If the user enabled internal clock ( {@link ClockSource#INTERNAL} ), the sender employs
 *       a CPU timer to block writes until it's time to encode the next bunch of samples
 *       according to the configured sample rate. This mode is useful when the user gets samples
 *       from a non-realtime source, e.g. from an audio file.</li>
 *   <li>If the user enabled external clock ( {@link ClockSource#EXTERNAL} ), the samples written
 *       to the sender are encoded and sent immediately, and hence the user is responsible to
 *       call write operation according to the sample rate. This mode is useful when the user
 *       gets samples from a realtime source with its own clock, e.g. from an audio device.
 *       Internal clock should not be used in this case because the audio device and the CPU
 *       might have slightly different clocks, and the difference will eventually lead to an
 *       underrun or an overrun.</li>
 * </ul>
 * <p>
 * <b>Thread safety</b>
 * <p>
 * Can be used concurrently.
 *
 *
 * <h2>Example</h2>
 * <pre>
 * {@code
 * RocSenderConfig senderConfig = RocSenderConfig.builder()
 *         .frameEncoding(
 *                 MediaEncoding.builder()
 *                         .rate(44100)
 *                         .format(Format.PCM_FLOAT32)
 *                         .channels(ChannelLayout.STEREO)
 *                         .build()
 *         )
 *         .fecEncoding(FecEncoding.RS8M)
 *         .clockSource(ClockSource.INTERNAL)
 *         .build();
 * try (
 *     RocContext context = new RocContext();
 *     RocSender sender = new RocSender(context, senderConfig);
 * ) {
 *     sender.connect(Slot.DEFAULT, Interface.AUDIO_SOURCE, new Endpoint("rtp+rs8m://0.0.0.0:10001"));
 *     sender.connect(Slot.DEFAULT, Interface.AUDIO_REPAIR, new Endpoint("rs8m://0.0.0.0:10002"));
 *     float[] samples = new float[] {2.0f, -2.0f};
 *     sender.write(samples);
 * }
 * }
 * </pre>
 *
 *
 * @see RocContext
 * @see RocSenderConfig
 * @see java.lang.AutoCloseable
 */
public class RocSender extends NativeObject {

    private static final Logger LOGGER = Logger.getLogger(RocSender.class.getName());

    private static long construct(RocContext context, RocSenderConfig config) throws RocException {
        Check.notNull(context, "RocContext");
        Check.notNull(config, "RocSenderConfig");

        try {
            LOGGER.log(Level.FINE, "entering RocSender(), contextPtr={0}, config={1}",
                    new Object[]{toHex(context.getPtr()), config});

            long ptr = nativeOpen(context.getPtr(), config);

            LOGGER.log(Level.FINE, "leaving RocSender(), ptr={0}", toHex(ptr));
            return ptr;
        } catch (Exception exc) {
            LOGGER.log(Level.SEVERE, "exception in RocSender(), exception={0}", exc);
            throw exc;
        }
    }

    private static void destroy(long ptr, RocContext context) {
        try {
            LOGGER.log(Level.FINE, "entering RocSender.close(), ptr={0}", toHex(ptr));

            nativeClose(ptr);

            LOGGER.log(Level.FINE, "leaving RocSender.close(), ptr={0}", toHex(ptr));
        } catch (RuntimeException exc) {
            LOGGER.log(Level.SEVERE, "exception in RocSender.close(), ptr={0}, exception={1}",
                    new Object[]{toHex(context.getPtr()), toHex(ptr), exc});
            throw exc;
        }
    }

    /**
     * Open a new sender.
     * Allocates and initializes a new sender, and attaches it to the context.
     *
     * @param context   should point to an opened context.
     * @param config    should point to an initialized config.
     *
     * @throws IllegalArgumentException   if the arguments are invalid.
     * @throws RocException               if operation failed.
     */
    public RocSender(RocContext context, RocSenderConfig config) throws RocException {
        super(construct(context, config), context, ptr -> destroy(ptr, context));
    }

    /**
     * Set sender interface configuration.
     * <p>
     * Updates configuration of specified interface of specified slot. If called, the call
     * should be done before calling roc_sender_bind() or {@link RocSender#connect()} for the
     * same interface.
     * <p>
     * Automatically initializes slot with given index if it's used first time.
     * <p>
     * If an error happens during configure, the whole slot is disabled and marked broken.
     * The slot index remains reserved. The user is responsible for removing the slot using
     * {@link RocSender#unlink()}, after which slot index can be reused.
     *
     * @param slot     specifies the sender slot index.
     * @param iface    specifies the sender interface.
     * @param config   should be an initialized config.
     *
     * @throws IllegalArgumentException   if the arguments are invalid.
     * @throws RocException               if slot is already bound or connected, or operation
     *                                    failed.
     */
    public void configure(Slot slot, Interface iface, InterfaceConfig config) throws RocException {
        Check.notNull(slot, "Slot");
        Check.notNull(iface, "Interface");
        Check.notNull(config, "InterfaceConfig");

        try {
            LOGGER.log(Level.FINE, "entering RocSender.configure(), ptr={0}, slot={1}, iface={2}, config={3}",
                    new Object[]{toHex(getPtr()), slot, iface, config});

            nativeConfigure(getPtr(), slot.getValue(), iface.value, config);

            LOGGER.log(Level.FINE, "leaving RocSender.configure(), ptr={0}", toHex(getPtr()));
        } catch (Exception exc) {
            LOGGER.log(Level.SEVERE, "exception in RocSender.configure(), ptr={0}, exception={1}",
                    new Object[]{toHex(getPtr()), exc});
            throw exc;
        }
    }

    /**
     * Connect the sender interface to a remote receiver endpoint.
     * <p>
     * Checks that the endpoint is valid and supported by the interface, allocates a new
     * outgoing port, and connects it to the remote endpoint.
     * <p>
     * Each slot's interface can be bound or connected only once. May be called multiple
     * times for different slots or interfaces.
     * <p>
     * Automatically initializes slot with given index if it's used first time.
     * <p>
     * If an error happens during connect, the whole slot is disabled and marked broken. The
     * slot index remains reserved. The user is responsible for removing the slot using
     * {@link RocSender#unlink()}, after which slot index can be reused.
     *
     * @param slot       specifies the sender slot.
     * @param iface      specifies the sender interface.
     * @param endpoint   specifies the receiver endpoint.
     *
     * @throws IllegalArgumentException   if the arguments are invalid.
     * @throws RocException               if resource allocation fails or operation failed.
     */
    public void connect(Slot slot, Interface iface, Endpoint endpoint) throws RocException {
        Check.notNull(slot, "Slot");
        Check.notNull(iface, "Interface");
        Check.notNull(endpoint, "Endpoint");

        try {
            LOGGER.log(Level.FINE, "entering RocSender.connect(), ptr={0}, slot={1}, iface={2}, endpoint={3}",
                    new Object[]{toHex(getPtr()), slot, iface, endpoint});

            nativeConnect(getPtr(), slot.getValue(), iface.value, endpoint);

            LOGGER.log(Level.FINE, "leaving RocSender.connect(), ptr={0}", toHex(getPtr()));
        } catch (Exception exc) {
            LOGGER.log(Level.SEVERE, "exception in RocSender.connect(), ptr={0}, exception={1}",
                    new Object[]{toHex(getPtr()), exc});
            throw exc;
        }
    }

    /**
     * Delete sender slot.
     * <p>
     * Disconnects, unbinds, and removes all slot interfaces and removes the slot. All
     * associated connections to remote peers are properly terminated.
     * <p>
     * After unlinking the slot, it can be re-created again by re-using slot index.
     *
     * @param slot   specifies the sender slot to delete.
     *
     * @throws IllegalArgumentException   if the arguments are invalid.
     * @throws RocException               if the slot does not exist or operation failed.
     */
    public void unlink(Slot slot) throws RocException {
        Check.notNull(slot, "Slot");

        try {
            LOGGER.log(Level.FINE, "entering RocSender.unlink(), ptr={0}, slot={1}",
                    new Object[]{toHex(getPtr()), slot});

            nativeUnlink(getPtr(), slot.getValue());

            LOGGER.log(Level.FINE, "leaving RocSender.unlink(), ptr={0}", toHex(getPtr()));
        } catch (Exception exc) {
            LOGGER.log(Level.SEVERE, "exception in RocSender.unlink(), ptr={0}, exception={1}",
                    new Object[]{toHex(getPtr()), exc});
            throw exc;
        }
    }

    /**
     * Encode samples to packets and transmit them to the receiver.
     * <p>
     * Encodes samples to packets and enqueues them for transmission by the network worker
     * thread of the context.
     * <p>
     * If {@link ClockSource#INTERNAL} is used, the function blocks until it's time to
     * transmit the samples according to the configured sample rate. The function returns
     * after encoding and enqueuing the packets, without waiting when the packets are
     * actually transmitted.
     * <p>
     * Until the sender is connected to at least one receiver, the stream is just dropped. If
     * the sender is connected to multiple receivers, the stream is duplicated to each of
     * them.
     *
     * @param samples   array of samples which will be fully copied into the sender.
     *
     * @throws IllegalArgumentException   if the arguments are invalid.
     * @throws RocException               if resource allocation fails or operation failed.
     */
    public void write(float[] samples) throws RocException {
        Check.notNull(samples, "samples");

        nativeWriteFloats(getPtr(), samples);
    }

    /**
     * Query sender slot metrics.
     *
     * @param slot   specifies the sender slot to query.
     * @return       sender metrics for the specified slot.
     *
     * @throws IllegalArgumentException   if the arguments are invalid.
     * @throws RocException               if the slot does not exist or operation failed.
     */
    public RocSenderMetrics query(Slot slot) throws RocException {
        Check.notNull(slot, "Slot");

        try {
            LOGGER.log(Level.FINE, "entering RocSender.query(), ptr={0}, slot={1}",
                    new Object[]{toHex(getPtr()), slot});

            RocSenderMetrics metrics = nativeQuery(getPtr(), slot.getValue());

            LOGGER.log(Level.FINE, "leaving RocSender.query(), ptr={0}, metrics={1}",
                    new Object[]{toHex(getPtr()), metrics});
            return metrics;
        } catch (Exception exc) {
            LOGGER.log(Level.SEVERE, "exception in RocSender.query(), ptr={0}, exception={1}",
                    new Object[]{toHex(getPtr()), exc});
            throw exc;
        }
    }

    private static native long nativeOpen(long contextPtr, RocSenderConfig config) throws RocException;
    private static native void nativeClose(long senderPtr);

    private native void nativeConfigure(long senderPtr, int slot, int iface, InterfaceConfig config) throws RocException;
    private native void nativeConnect(long senderPtr, int slot, int iface, Endpoint endpoint) throws RocException;
    private native void nativeUnlink(long senderPtr, int slot) throws RocException;

    private native void nativeWriteFloats(long senderPtr, float[] samples) throws RocException;
    private native RocSenderMetrics nativeQuery(long senderPtr, int slot) throws RocException;
}
