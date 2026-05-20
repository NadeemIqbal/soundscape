package io.github.nadeemiqbal.soundscape.core

public sealed class SoundscapeException(message: String, cause: Throwable? = null) :
    RuntimeException(message, cause) {

    public class UnsupportedFormat(format: ContainerFormat, target: String) :
        SoundscapeException("Format $format is not supported on $target")

    public class SourceUnavailable(source: AudioSource, cause: Throwable? = null) :
        SoundscapeException("Cannot open audio source: $source", cause)

    public class PermissionDenied(permission: String) :
        SoundscapeException("Permission denied: $permission")

    public class AudioRouteUnavailable(route: AudioRoute) :
        SoundscapeException("Audio route unavailable: $route")

    public class DeviceBusy(message: String) : SoundscapeException(message)

    public class StreamingError(message: String, cause: Throwable? = null) :
        SoundscapeException(message, cause)

    public class TranscriptionUnavailable(reason: String) :
        SoundscapeException("Transcription unavailable: $reason")

    public class BackgroundControlUnavailable(message: String) : SoundscapeException(message)

    public class PlatformError(message: String, cause: Throwable? = null) :
        SoundscapeException(message, cause)
}
