# ExoPlayer VP9 Alpha Test App

A minimal Android app that plays a transparent VP9 WebM with ExoPlayer, using the
[exoplayer_alpha fork](https://github.com/MediaCacheDev/exoplayer-vp9-alpha/tree/feature/vp9-alpha-decoder) of
Media3 and its `decoder_vp9_alpha` module.

## Overview

The app is an ordinary ExoPlayer setup with one custom renderer. ExoPlayer's `AssetDataSource`
reads `asset:///test_webm.webm`, the fork's `MatroskaExtractor` demuxes it and keeps each frame's
alpha (the WebM `BlockAdditional` with BlockAddID 1), and `Vp9AlphaVideoRenderer` decodes with
FFmpeg's libvpx-vp9 a few frames ahead of playback. The frames are drawn into a
`Vp9AlphaTextureView` over a checkerboard, so the transparency shows.

```kotlin
lateinit var renderer: Vp9AlphaVideoRenderer
val player = ExoPlayer.Builder(context) { handler, videoListener, _, _, _ ->
    renderer = Vp9AlphaVideoRenderer(0, handler, videoListener, 10)
    arrayOf<Renderer>(renderer)
}.build()
player.createMessage(renderer)
    .setType(Renderer.MSG_SET_VIDEO_OUTPUT)
    .setPayload(textureView)
    .send()
player.setMediaItem(MediaItem.fromUri("asset:///test_webm.webm"))
player.prepare()
player.play()
```

Any URI ExoPlayer can open (http(s), `file://`, `content://`) works the same way.

## Architecture

```
┌─────────────────────────────────────────────────────┐
│                  MainActivity                       │
├─────────────────────────────────────────────────────┤
│  ExoPlayer                                          │
│  - AssetDataSource (or any DataSource)              │
│  - MatroskaExtractor (fork): VP9 + alpha            │
│    BlockAdditional as supplemental data             │
│  - Vp9AlphaVideoRenderer: libvpx-vp9 via FFmpeg,    │
│    YUVA420P frames                                  │
├─────────────────────────────────────────────────────┤
│  Vp9AlphaTextureView                                │
│  - YUVA → RGBA shader, premultiplied alpha          │
└─────────────────────────────────────────────────────┘
```

## Building

The app builds Media3 from the fork's source, so the fork has to sit next to this repo:

```
code/
├── android_test_exowebmalpha/   (this repo)
└── exoplayer_alpha/media/       (git clone -b feature/vp9-alpha-decoder https://github.com/MediaCacheDev/exoplayer-vp9-alpha.git exoplayer_alpha/media)
```

Build FFmpeg for the decoder module once (see its `README.md`):

```bash
export ANDROID_NDK_HOME=/path/to/android-ndk
cd ../exoplayer_alpha/media/libraries/decoder_vp9_alpha/src/main/jni
./build_ffmpeg.sh
```

Then build and install:

```bash
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

## License

Apache License 2.0 (same as ExoPlayer). The FFmpeg build in the decoder module is LGPL.
