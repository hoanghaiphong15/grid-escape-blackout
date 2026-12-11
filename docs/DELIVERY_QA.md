# BLACKOUT v0.2 - coursework delivery checks (10 December 2026)

## Implemented and exercised locally

| Requirement / check | Evidence |
|---|---|
| Five Lab presets; paired cost/expansion/heap/search-time table | `evidence/v2/lab-weighted.png`, `lab-detour.png` (offscreen renders) |
| Edit and unblock while playback continues, costs 4 -> 6 -> 4 | `evidence/v2/lab-tests.txt`; mouse events on the real Swing component |
| Both algorithms, 20/50/100-agent tables, reset and cleanup | Same executable Lab suite |
| Core optimality against independent Bellman-Ford | `evidence/v2/core-regression.txt` |
| Gate/perception/controller rules, two missions and accelerated soak | `evidence/v2/game-tests.txt` |
| Static/batch/dynamic experiment coverage and paired cost agreement | `evidence/coursework/validation.json` and CSVs |
| Current runtime matches measured algorithm classes | `measured_core_class_sha256` in validation metadata |
| Packaging excludes local/hidden/third-party files; required inputs enforced | `python tools/test_packaging.py` |
| Both actual ZIPs: extract to paths with spaces, rebuild, compare class/resource bytes, run core/Lab/game suites | `python tools/verify_delivery.py` |
| PDF uses validated current measurements, Java sources and JAR | `tools/build_report.py`; 24-page/heading/hash guards |

`report/chapters.json` is the editable prose source. PDF, HTML, resolved report_content.json and SVG charts are generated outputs. The report has 20 main pages plus cover, contents, references and reproduction appendix. Source references identify downloaded course PDFs as separate from the deliverable package.

The CI workflow now includes Java 17 Linux/Windows jobs, game/core/Lab suites, quick benchmark validation and packaging regression. A local pass does not establish that these changes have run on GitHub; inspect the run for the actual revision after pushing.

## Submission acceptance still requiring the presenter

- Confirm name/student ID, individual/topic approval and exact official cutoff. No deadline is inferred from “one week”.
- On the presentation machine, launch from a freshly extracted ZIP and test actual keys, focus changes, window scaling, file dialogs, win/loss, sound/mute and closing/reopening the Lab.
- Rehearse the catalog live-edit example and explain source-fixed cost versus remaining-route cost after movement.
- Explain heuristic consistency, lazy heap entries, full replanning/revision ownership, FIFO trade-offs, memory proxy limitations and soft budget overruns.
- Apply course AI-assistance disclosure rules and submit through the official channel. No upload or submission is claimed here.

Historical design backlogs and older evidence remain labeled as snapshots. Native screenshots/audio tests and human difficulty acceptance are not inferred from offscreen component renders or accelerated simulation checks.
