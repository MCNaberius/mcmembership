# Environment

This document describes the environment variables and infrastructure configuration used when
building, publishing, and running MCMembership. Runtime plugin behavior is configured through
`config.yml` in the `plugins/MCMembership` folder (see the [`README.md`](../../README.md)); the
variables below cover the build and the optional external databases.

## Build and publish variables

Building needs no credentials. MCIdentity is bound reflectively at runtime rather than compiled
against, so `./gradlew build` resolves only public repositories.

GitHub Packages authentication is required solely to **publish** the `api`, `common`, and
`bukkit` libraries. The token needs the `write:packages` scope.

```bash
# GitHub account name used for GitHub Packages authentication.
export GITHUB_ACTOR=your_github_username

# GitHub token with the write:packages scope. Only needed to publish.
export GITHUB_TOKEN=your_github_token
```

## Optional jar export path

The `platforms:engine` module builds the single universal jar distributed for every platform, and
it exposes an `exportJar` task that copies the freshly built jar to the repository root `build/`
directory after a build, and additionally to a local path — for example a test server `plugins/`
folder — when one is set. The local path is optional; when unset, only the root `build/` copy is made. (The former per-platform `SPIGOTMC_PLUGIN_JAR_PATH`, `PAPERMC_PLUGIN_JAR_PATH`, and
`FOLIAMC_PLUGIN_JAR_PATH` variables were removed together with the per-platform export tasks, since
the engine now produces the one distributed jar.)

```bash
# Copy the built universal jar to this path after a build (e.g. a test server plugins/ folder).
export ENGINE_PLUGIN_JAR_PATH=your_server_plugins_path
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
