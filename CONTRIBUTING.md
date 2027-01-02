# Contributing

## Development

With [direnv](https://direnv.net/), `direnv allow` enters the development shell automatically.
Otherwise, run `nix develop` first.

```console
# Run the unit tests
gradle testDebugUnitTest :core:test

# Format the code
nix fmt
```

The reasons behind the design are recorded in [`doc/adr`](./doc/adr).

## Commits

Use [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/).
