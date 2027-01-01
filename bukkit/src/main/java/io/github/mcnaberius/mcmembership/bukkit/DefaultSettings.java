package io.github.mcnaberius.mcmembership.bukkit;

/** Every setting of this plugin with its default. The database of MCLibs holds what differs. */
public final class DefaultSettings {

    /** YAML with a comment above each setting, which the AI reads. */
    public static final String YAML = """
        # MCMembership — default settings.

        # Head textures for the /membership GUI, keyed by membership type. Any type
        # without an entry here (including titles such as zombie_slayer or champion)
        # falls back to the "default" texture.
        types:
          default: eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMzcyNWRhODJhYTBhZGU1ZDUyYmQyMDI0ZjRiYzFkMDE5ZmMwMzBlOWVjNWUwZWMxNThjN2Y5YTZhYTBjNDNiYSJ9fX0=
          vip: eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZmRiODhmMjZjN2ZjYTQ1MGE1NGI2OTM5YjZmNzRkMzI0Yzg0ZWYyMTM4OTY3MDQ2ZTA5Y2U5OTZiNGE0ODkyMyJ9fX0=
          mvp: eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZGIxODdlNDE1NjQwZGEwNTcyNjBkMTMwMDk5ODBjMDcyOTRmYzJkNzI0MGNlYzZmOWUzOTA3OTZjYmIxOTQ4NCJ9fX0=

        database:
          # Type of database: sqlite, mysql, postgresql, mongodb, central
          # "central" keeps every membership on the central server configured in
          # 'central_server' below, shared by every server on the network.
          type: "sqlite"

          sqlite:
            file: "mcmembership.db"

          mysql:
            host: "localhost"
            port: 3306
            database: "mcmembership"
            username: "root"
            password: ""
            # false encrypts when the server can. true also refuses a server without a
            # valid certificate for the host.
            ssl: false

          postgresql:
            host: "localhost"
            port: 5432
            database: "mcmembership"
            username: "postgres"
            password: ""
            # false encrypts when the server can. true also refuses a server without a
            # valid certificate for the host.
            ssl: false

          mongodb:
            connection_string: "mongodb://localhost:27017"
            database: "mcmembership"

        # Central server (MCEngine/server-axum), used when database.type is
        # "central". Every game server on the network, and every plugin on it, points
        # at the same deployment.
        central_server:
          # Base URL of the central server (no trailing slash). It must use https,
          # except for a server on this machine.
          url: "https://api.server.com"
          # An issued key of the central server ("mcc_..."), recommended: one per game
          # server, scoped to what its plugins need. It signs each request and is never
          # sent. The master key (MCCENTRAL_SERVER_API_KEY) works too.
          token: ""
          # HTTP request timeout in seconds
          timeout_seconds: 120

        cache:
          # How often (in minutes) unused answers are removed from memory. An answer is
          # used for at most one minute, whatever this says.
          prune_interval_minutes: 5
        """;

    private DefaultSettings() {
    }
}
