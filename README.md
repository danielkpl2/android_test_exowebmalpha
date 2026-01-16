# ExoPlayer VP9 Alpha Test App

A standalone Android app to test VP9 video playback with alpha transparency using the `decoder_vp9_alpha` module from the ExoPlayer fork.

## Overview

This app demonstrates VP9 alpha video playback using FFmpeg's demuxer for proper WebM alpha extraction. It uses the `FfmpegVp9AlphaPlayer` class which bypasses ExoPlayer's built-in `MatroskaExtractor` (which doesn't support VP9 alpha's BlockAdditional data).

## Features

- VP9 video with YUVA420P alpha channel support
- FFmpeg-based demuxing for proper alpha extraction
- OpenGL ES rendering with YUVA-to-RGBA shader conversion
- Premultiplied alpha blending
- Checkerboard background to visualize transparency

## Architecture

```
┌─────────────────────────────────────────────────────┐
│                  MainActivity                        │
├─────────────────────────────────────────────────────┤
│                FfmpegVp9AlphaPlayer                  │
│  - Uses FFmpeg demuxer (avformat) directly          │
│  - Decodes with libvpx-vp9 (supports alpha)         │
│  - Outputs YUVA420P frames                          │
├─────────────────────────────────────────────────────┤
│               Vp9AlphaTextureView                    │
│  - TextureView-based GL renderer                    │
│  - YUVA → RGBA fragment shader                      │
│  - Premultiplied alpha blending                     │
└─────────────────────────────────────────────────────┘
```

## Dependencies

- `lib-decoder-vp9-alpha-release.aar` - Custom ExoPlayer decoder module with:
  - FFmpeg 6.1 (libavformat, libavcodec, libavutil)
  - libvpx-vp9 for VP9 alpha decoding
  - JNI bindings for file-based demuxing

## Building

1. Ensure you have the `lib-decoder-vp9-alpha-release.aar` in `app/libs/`

2. Build and run:
   ```bash
   ./gradlew assembleDebug
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

## Why FFmpeg Demuxer?

ExoPlayer's built-in `MatroskaExtractor` doesn't extract VP9 alpha data from WebM files. VP9 alpha is encoded as:
- Main video data in WebM `Block` elements
- Alpha plane data in `BlockAdditional` elements (BlockAddID=1)

FFmpeg's `matroska` demuxer properly combines these into single packets that the `libvpx-vp9` decoder can process to output YUVA420P frames.

## License

Apache License 2.0 (same as ExoPlayer)
