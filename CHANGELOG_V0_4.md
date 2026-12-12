# BLACKOUT v0.4 · Campaign playtest

- Five hand-built missions, each with its own map, patrol routes and time limit. Select with the arrow keys, number keys or mouse. Clear a mission to unlock the next one.
- Training Facility introduces the basics. Blackout retains the original Sector 07 gate detours. Silent Warehouse adds shadow, footstep noise, crates and a directional sound lure.
- Security Complex adds rotating cameras, pulsing laser strips and shared sightings. New relay activations disable the sensors for three seconds. Final Protocol adds a third circuit and a timed escape with faster guards.
- Best stars, fastest clear and high score are kept independently for each mission in `save/campaign-v04.properties` under the working directory. Save errors leave the session playable. A restart begins the current mission again.
- `CampaignTests` drives ordinary movement, hack and lure actions on the five missions for both enemy planners. Isolated tests also exercise sensing, radio, cooldowns, save recovery and gate configurations.
- This is an offline Java 17 playtest. Campaign balance still needs human feedback. The v0.2 coursework report is a previous revision.
