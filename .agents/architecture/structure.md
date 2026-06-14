# Architecture & Technical Standards

## Project Structure

Maintain the sub-module architecture:

- `api`
- `common`
- `platforms`

Additional rules:

- `api` and `common` must ALWAYS be pure Java and use `CompletableFuture`.
- `api` submodule must contain ONLY interfaces.
- `common` submodule is strictly for getting and setting data from the Database.
- `platforms` submodule is dedicated to handling platform-specific implementations and integrations.
