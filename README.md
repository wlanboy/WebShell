![Java CI with Maven](https://github.com/wlanboy/WebShell/workflows/Java%20CI%20with%20Maven/badge.svg?branch=main)

# WebShell

WebShell is a browser-based terminal frontend for executing shell commands on a remote host.
It provides a TUI-like interface directly in the browser — no SSH client, no VPN, no additional tooling required.
Useful for quick access to a containerized environment, a dev machine, or any host that is reachable via HTTP.

**Features**
- Full-screen terminal UI with macOS-style titlebar
- Command history navigation via `↑` / `↓` arrow keys
- Inline output — commands and results appear in sequence, like a real shell session
- Built-in commands: `clear`, `help`
- Commands with a non-zero exit code are highlighted as errors
- Execution timeout (default 30 seconds) with forced process termination
- Form-based login with BCrypt-hashed passwords (Spring Security) and logout button
- Account lock for 5 minutes after 5 failed logins in a row
- Runs as a single self-contained JAR or Docker container

![WebShell TUI](screenshots/tui.png)

## Dependencies
- Java 25
- Maven 3.9

## Users
Two users are pre-configured in `application.yml`:

| Username | Role  |
|----------|-------|
| `user`   | SHELL |
| `test`   | SHELL |

The default passwords equal the user names (`user`/`user`, `test`/`test`). Change them before you expose the application.

Passwords are stored as BCrypt hashes. To set your own passwords:
1. Generate a hash, for example with `htpasswd -bnBC 10 "" 'your-password' | tr -d ':\n'`
2. Set it as `userpassword` and `testpassword`, either in [application.yml](src/main/resources/application.yml) or with the environment variables `USERPASSWORD` and `TESTPASSWORD`

After 5 failed logins in a row WebShell locks the account for 5 minutes. During that time even the correct password fails. The lock applies to the user name, not to the client, so an attacker can also lock out a legitimate user for that time.

## Build

```bash
./mvnw verify
```

## Run

### Windows
```bat
java -jar target\webshell-0.1.2-SNAPSHOT.jar
```

### Linux
```bash
java -jar target/webshell-0.1.2-SNAPSHOT.jar
```

### Port
The default port is `8001`. Override with the `PORT` environment variable:

```bash
PORT=9000 java -jar target/webshell-0.1.2-SNAPSHOT.jar
```

## Docker Hub
https://hub.docker.com/r/wlanboy/webshell

## Docker build
```bash
docker build --build-arg REVISION=$(git rev-parse HEAD) -f Dockerfile.25 -t webshell:latest .
```

## Docker run
```bash
docker run --name webshell -d --read-only --tmpfs /tmp -p 8080:8001 wlanboy/webshell:latest
```

Commands run inside the container and use its `/tmp` as working directory. Do not mount the host's `/tmp` or other host directories, because every logged-in user can read and change them.

Override port:
```bash
docker run --name webshell -d --read-only --tmpfs /tmp -p 9000:9000 -e PORT=9000 wlanboy/webshell:latest
```

`/livez` and `/readyz` answer without login and serve as health checks.

`/llms.txt` also answers without login. It returns a short description of WebShell for LLMs following [llmstxt.org](https://llmstxt.org/), the source is [src/main/resources/static/llms.txt](src/main/resources/static/llms.txt).

## Behavior

- Commands run without a shell: no pipes, redirects, variables or globs.
  Arguments can be quoted with `'single'` or `"double"` quotes, and `\` escapes a single character.
- Commands run in `/tmp` as working directory (default).
- Commands get no input. Programs that read stdin, such as `cat` without arguments, end immediately.
- WebShell kills commands that run longer than **30 seconds** (default), together with their child processes.
- WebShell limits the output to **1 MB** (default) and kills a command that writes more.
- A non-zero exit code, a timeout or a killed command returns **HTTP 422**, and the UI shows the output as an error.
- Empty or unparsable command lines return **HTTP 400**.
- stderr is merged into stdout.
- `/execute`, `/login` and `/logout` require a CSRF token. The server sets it as `XSRF-TOKEN` cookie, and the UI sends it back as `X-XSRF-TOKEN` header or `_csrf` form field.
- A Content Security Policy allows scripts and styles only from the application itself.

Working directory, timeout and output limit are set in `application.yml` and can be overridden with environment variables:

| Property              | Environment variable   | Default |
|-----------------------|------------------------|---------|
| `webshell.workdir`    | `WEBSHELL_WORKDIR`     | `/tmp`  |
| `webshell.timeout`    | `WEBSHELL_TIMEOUT`     | `30s`   |
| `webshell.max-output` | `WEBSHELL_MAX_OUTPUT`  | `1MB`   |
