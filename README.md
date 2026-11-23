# Link Studio

Working Java implementation of portfolio Project 4, with a browser frontend served by Spring Boot.

## Run

Requires JDK 21 or newer. Verified here with JDK 25.0.1 on macOS. Open a terminal in this directory:

```sh
./mvnw -B verify
./run.sh
```

Then open http://127.0.0.1:8084. `Ctrl-C` stops the server. The packaged JAR can be launched directly with `java -jar target/link-studio-1.0.0.jar`. Maven Wrapper downloads Maven and dependencies on first build; after building, normal operation is offline. The app binds only to localhost.

## Use

Enter an HTTP/HTTPS destination and optional label, create a link, and copy or open the generated short URL. Visits are counted on each 307 redirect. Search filters your collection. Delete asks for confirmation and removes the mapping. The API explorer is at `/api.html`.

API: `POST /api/links` with JSON `{"url":"https://example.com","title":"Example"}` returns 201 and a code. `GET /api/links` lists records; `GET /api/links/{code}` inspects; `DELETE /api/links/{code}` returns 204; `GET /s/{code}` increments and redirects. Invalid input returns 400; missing codes return 404. SQLite is stored in `data/links.db`. Back up that file with the app stopped. Do not delete it to restart the app; records persist normally.

The controller validates inputs and uses prepared SQL. A primary key prevents code overwrite; collision retry is bounded. Counter increments happen atomically inside SQLite. Public hosting, accounts, abuse prevention and expiration are future scope.

## Verification and maintenance

`./mvnw verify` executes the committed JUnit tests and creates a packaged JAR. Reports are in `target/surefire-reports`. Keep runtime data out of Git. Review dependency versions and licenses before publishing. A repository license and remote publication remain owner decisions. See `COMPLETION_REPORT.md` for actual evidence and limitations. The original master handbook is retained as the instruction reference.
