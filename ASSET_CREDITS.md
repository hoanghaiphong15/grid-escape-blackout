# BLACKOUT asset provenance

All runtime pixel artwork in this build is authored as original Java2D pixel patterns in `src/SpriteAtlas.java`. The map textures, helmet/armor sprites, walk frames, terminals, cores, gates, vision overlays and interface are project-created code assets. There are no downloaded art packs or AI-generated image assets in this release.

The five short sound cues in `resources/audio/` are original synthesized PCM WAVs produced by `tools/build_game_audio.py` using mathematical waveforms. No third-party recordings or music are included. Sound playback is optional and falls back to silence when an audio device is unavailable.

The system supplies the logical SansSerif and Monospaced fonts; no font binaries are bundled. The research plan links potential third-party asset sources, but those assets are not part of the game package.
