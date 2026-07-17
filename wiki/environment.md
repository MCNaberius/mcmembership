# Environment

This document describes the environment variables and infrastructure configuration used when
building, publishing, and running MCMembership. Runtime plugin behavior is configured through
`config.yml` in the `plugins/MCMembership` folder (see the [`README.md`](../README.md)); the
variables below cover the build and the optional external databases.

## Build and publish variables

GitHub Packages authentication is required to resolve the MCIdentity `compileOnly` artifacts
and to publish the `api`, `common`, and `bukkit` libraries. The token needs the
`read:packages` scope to build and `write:packages` to publish.

```bash
# GitHub account name used for GitHub Packages authentication.
export GITHUB_ACTOR=your_github_username

# GitHub token with read:packages (build) and write:packages (publish) scopes.
export GITHUB_TOKEN=your_github_token
```

## Optional jar export paths

Each platform module exposes an `exportJar` task that copies the freshly built plugin jar to a
local path, for example a test server `plugins/` folder. Each path is optional; when unset the
export step is skipped.

```bash
# Copy the built jar for the matching platform to this path after a build.
export SPIGOTMC_PLUGIN_JAR_PATH=your_spigot_server_plugins_path
export PAPERMC_PLUGIN_JAR_PATH=your_paper_server_plugins_path
export FOLIAMC_PLUGIN_JAR_PATH=your_folia_server_plugins_path
```

## External database examples

SQLite is the default and needs no external service. The examples below start a database only
when MySQL, PostgreSQL, or MongoDB is selected as `database.type` in `config.yml`. Replace the
placeholder credentials and keep them out of version control.

```yaml
# docker-compose.yml — optional database services for MCMembership.
services:
  mysql:
    image: mysql:8
    environment:
      MYSQL_DATABASE: mcmembership
      MYSQL_USER: your_mysql_user
      MYSQL_PASSWORD: your_mysql_password
      MYSQL_ROOT_PASSWORD: your_mysql_root_password
    ports:
      - "3306:3306"

  postgres:
    image: postgres:16
    environment:
      POSTGRES_DB: mcmembership
      POSTGRES_USER: your_postgres_user
      POSTGRES_PASSWORD: your_postgres_password
    ports:
      - "5432:5432"

  mongodb:
    image: mongo:7
    environment:
      MONGO_INITDB_DATABASE: mcmembership
    ports:
      - "27017:27017"
```

The matching connection details (host, port, database, username, password) are set in the
`database` section of `config.yml`, not through environment variables.
