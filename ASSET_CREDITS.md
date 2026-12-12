# BLACKOUT asset provenance

Runtime artwork uses original Java2D drawing code in `src/SpriteAtlas.java`, `src/SectorArt.java`, `src/SectorView.java` and `src/GamePanel.java`. The city skyline, courier, maps, sprites and interface are drawn by the game. No downloaded art packs are required.

The ten sound cues in `resources/audio/` are original synthesized PCM WAVs produced by `tools/build_game_audio.py` using mathematical waveforms. No third-party recordings or music are included. Sound playback is optional and falls back to silence when an audio device is unavailable.

The system supplies the logical SansSerif and Monospaced fonts; no font binaries are bundled. The research plan links potential third-party asset sources, but those assets are not part of the game package.
