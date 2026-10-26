# CampusTrackr

A lost and found that gets things back to their owners. Report it, search it in plain words, prove it's yours, and arrange the return without giving out your number.

CS Bootcamp 2026 · Pre-Bootcamp Project Proposal · Team **git inet** · Pilot site: BatStateU Alangilan

## What's in this repository

| Path | What it is |
| --- | --- |
| [`CampusTrackr_Proposal.html`](CampusTrackr_Proposal.html) | The proposal as a web page. Works offline; open it in a browser. |
| [`CampusTrackr-Project-Documentation.md`](CampusTrackr-Project-Documentation.md) | Full documentation: the proposal (Part I), UI/UX design (Part II), system documentation (Part III). |
| [`DESIGN.md`](DESIGN.md) | The design system: tokens, components and rules. |
| [`CLAUDE.md`](CLAUDE.md) | Build rules and the milestone plan. |
| [`campus-map/`](campus-map/) | 3D map prototype of the Alangilan campus, divided by floor. |
| `.impeccable/design.json` | Design system sidecar for the impeccable tooling. |

## Quickstart

The app is being built in milestones; see the build plan in [`CLAUDE.md`](CLAUDE.md).

```bash
npm install
npm run dev     # http://localhost:5173
```

To try the map prototype, serve its folder over HTTP (browsers block `fetch` on `file://`):

```bash
python -m http.server 8000 -d campus-map
```

Map data © OpenStreetMap contributors (ODbL).
