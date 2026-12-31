# Java examples

These examples show basic sender and receiver usage with roc-java.

## Build

Build the JNI bindings and examples from the repository root:

```bash
./gradlew :examples:classes
```

Running the examples needs a native Roc Toolkit library (`libroc`) available on the system and the JNI library built by this project. See the main [README](../README.md) for setup details.

## Sender

`SenderSineWave` generates a 10 second sine wave and sends it to a receiver.

Start a receiver first (for example, roc-recv):

```bash
roc-recv -vv -s rtp+rs8m::10001 -r rs8m::10002 -c rtcp::10003
```

Then run the Java sender:

```bash
./gradlew :examples:runSender
```

## Receiver

`Receiver` listens on local ports and plays received audio through system audio.

Start the Java receiver:

```bash
./gradlew :examples:runReceiver
```

Then send audio from roc-send:

```bash
roc-send -vv -s rtp+rs8m:127.0.0.1:10001 -r rs8m:127.0.0.1:10002 -c rtcp:127.0.0.1:10003 -i ./file.wav
```

You can also run the Java sender and receiver together (start the receiver first).
