<!-- BEGIN PLANE PROJECT -->

## Plane project

- Workspace: Personal
- Workspace slug: personal
- Workspace ID: c51280e8-6121-4a07-b25a-244d6dc466b2
- Name: Impulse Mirror Android
- Identifier: IMA
- Project ID: f79c172f-243b-4d93-8a65-660fc436d3d0
- Plane URL: https://plane.audiopoesis.com
<!-- END PLANE PROJECT -->

Native Android port of https://github.com/crs48/impulse-mirror (read-only reference for product and design rules).

Kitchen contract: v5

- How to build, run and debug: [docs/agents/development.md](docs/agents/development.md).
- Checks and when to run them: [docs/agents/verify.md](docs/agents/verify.md).
- Domain terms: [GLOSSARY.md](GLOSSARY.md). Trade-offs: [docs/adr/](docs/adr). Non-goals: [docs/out-of-scope/](docs/out-of-scope).
- Product and design rules come from the upstream iOS app, read-only at https://github.com/crs48/impulse-mirror (its `CLAUDE.md` holds the data-model rules). Keep copy and behaviour aligned unless an ADR here says why not.
- Reflections never leave the device: no backup, no analytics, and no network use except checking a website the user adds and fetching its icon ([docs/adr/0006-website-icons.md](docs/adr/0006-website-icons.md)).
