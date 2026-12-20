# SRSPro

This repository contains the implementation of SRSPro described in the paper
**SRSPro: Detecting Logic Bugs in DBMSs via Set Relation Synthesis and Propagation**.

SRSPro tests database systems by checking set relations between generated SQL
queries and propagating those relations through shared operations. It is built
on [SQLancer](https://github.com/sqlancer/sqlancer) and includes SRSPro oracles
for MySQL, MariaDB, TiDB, PostgreSQL, DuckDB, and SQLite.

## Build

Requirements: JDK 11 or newer, Maven 3.8 or newer, and access to Maven repositories
for the first build.

```sh
mvn clean package
```

The build runs the regression tests and creates `target/sqlancer-2.0.0.jar` and
its runtime dependencies in `target/lib/`. Keep the JAR and `lib/` together.

## Quick run (no database server needed)

Run a 30-second campaign against an in-memory DuckDB database:

```sh
java -jar target/sqlancer-2.0.0.jar \
  --num-threads 1 --timeout-seconds 30 \
  duckdb --oracle SRSPRO --srs-statistics true
```

## Run against a database server

Start a dedicated test server and use an account allowed to create and drop test
databases and their objects. SRSPro creates and drops databases with the selected
prefix.

Example for MySQL (replace the credentials with your test account):

```sh
java -jar target/sqlancer-2.0.0.jar \
  --host 127.0.0.1 --port 3306 \
  --username YOUR_USER --password YOUR_PASSWORD \
  --database-prefix srspro --num-threads 1 --timeout-seconds 60 \
  mysql --oracle SRSPRO --srs-statistics true
```

For other servers, change the command and connection settings:

| Database | Command | Typical port |
| --- | --- | --- |
| MySQL | `mysql` | 3306 |
| MariaDB | `mariadb` | 3306 |
| TiDB | `tidb` | 4000 |
| PostgreSQL | `postgres` | 5432 |

Global options go before the database command; oracle options go after it.
Always select `--oracle SRSPRO` explicitly. Give concurrent campaigns distinct
database prefixes. Logs and potential bug reports are written to `logs/`.
Use `--srs-rule N` after the database command to force a supported rule.
Rules 1-25 implement the paper's 89 synthesis rules. Rules 26-30 test DBMS-specific
features and are outside those 89 rules. In this release, only PostgreSQL has one of
them: rule 28, which tests partitioned tables.

Display all options:

```sh
java -jar target/sqlancer-2.0.0.jar --help
```

The help command returns exit code 255 by default, even when usage is printed
successfully. Potential bug reports require manual verification.

## Tests

```sh
mvn test
```

The default suite includes in-memory DuckDB checks. Optional MySQL and PostgreSQL
integration checks run when `SRS_TEST_MYSQL_JDBC_URL` or `SRS_TEST_JDBC_URL` is set,
respectively. Supply their credentials through `SRS_TEST_MYSQL_USER` /
`SRS_TEST_MYSQL_PASSWORD` or `SRS_TEST_PG_USER` / `SRS_TEST_PG_PASSWORD`.

## License

SQLancer's MIT license and copyright notice are preserved in [LICENSE.md](LICENSE.md).
