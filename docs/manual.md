# Spring Boot Security Starter: User Manual

| | |
|---|---|
| **Version** | 1.0.0 |
| **Date** | December 2026 |
| **Author** | Dhananjana Keshara (D. Kezara) |
| **Repository** | [github.com/d-keshara/spring-boot-security-starter](https://github.com/d-keshara/spring-boot-security-starter) |
| **Licence** | MIT |

## Contents

1. [What it does](#1-what-it-does)
2. [Requirements](#2-requirements)
3. [Installation](#3-installation)
4. [Quick start on Windows](#4-quick-start-on-windows)
5. [Quick start with curl](#5-quick-start-with-curl)
6. [Reading the answers](#6-reading-the-answers)
7. [Address reference](#7-address-reference)
8. [Creating the first admin](#8-creating-the-first-admin)
9. [Settings](#9-settings)
10. [Adding your own feature](#10-adding-your-own-feature)
11. [Before you go live](#11-before-you-go-live)
12. [Troubleshooting](#12-troubleshooting)
13. [Personal data](#13-personal-data)
14. [Updating and removing](#14-updating-and-removing)
15. [Support](#15-support)

## 1. What it does

This is a small API that other programs, such as a website or mobile app, can call. It has no web pages of its own. People can register, log in and keep private notes. Admins can list users and disable them.

## 2. Requirements

| Item | Needed |
|---|---|
| Java | A JDK, version 21 or newer |
| Maven | Not needed. The wrapper downloads it. |
| Internet | For the first start, to download Maven and the libraries |
| Database | Not needed. A sample one is included. |

Check your Java with `java -version`.

## 3. Installation

```text
git clone https://github.com/d-keshara/spring-boot-security-starter.git
```

Or choose **Code > Download ZIP** on GitHub and extract it.

## 4. Quick start on Windows

1. Double-click `Start.bat` and wait for `Started StarterApplication`.
2. Double-click `Try It.bat`. Each step should show `OK`.
3. Close the Start window to stop the app.

An `OK 401` or `OK 403` line is good news. It means a request that should be refused was refused.

## 5. Quick start with curl

Start the app with `sh mvnw spring-boot:run`. In another terminal:

```text
# Register
curl -X POST http://localhost:8080/api/auth/register -H "Content-Type: application/json" -d '{"username":"nimal","password":"made-up-pass-1"}'

# Log in, then copy the token from the answer
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d '{"username":"nimal","password":"made-up-pass-1"}'

# Use the token
curl http://localhost:8080/api/me -H "Authorization: Bearer PASTE_TOKEN_HERE"
```

## 6. Reading the answers

| Code | Meaning |
|---|---|
| 200, 201, 204 | It worked. 201 means something was created, and 204 has no content. |
| 400 | Something in the request is not valid |
| 401 | Not logged in, or the login failed |
| 403 | Logged in but not allowed, or the password check failed |
| 404 | Not found, or it belongs to someone else |
| 409 | The username is taken |
| 429 | Too many attempts. The `Retry-After` header says how many seconds to wait. |
| 500 | An unexpected error. Search the log for the `errorId`. |

Errors look like this:

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Some fields are not valid.",
  "instance": "/api/auth/register",
  "fields": { "password": "size must be between 12 and 64" }
}
```

## 7. Address reference

Send JSON with `Content-Type: application/json`. Send the token as `Authorization: Bearer TOKEN`.

| Method and address | Who | JSON to send |
|---|---|---|
| `POST /api/auth/register` | Anyone | `username`, `password` |
| `POST /api/auth/login` | Anyone | `username`, `password` |
| `POST /api/auth/logout` | Logged in | None |
| `GET /api/me` | Logged in | None |
| `POST /api/me/password` | Logged in | `currentPassword`, `newPassword` |
| `DELETE /api/me` | Logged in | `password` |
| `GET /api/notes` | Logged in | None. Returns your newest 100. |
| `POST /api/notes` | Logged in | `text` |
| `GET /api/notes/{id}` | Owner | None |
| `DELETE /api/notes/{id}` | Owner | None |
| `GET /api/admin/users?page=0` | Admin | None. Returns 50 on each page. |
| `PUT /api/admin/users/{id}/enabled` | Admin | `enabled`: `true` or `false` |

**Rules:** a username has 3 to 30 letters, numbers or `_`, and capitals do not matter. A password has 12 to 64 characters. A note has up to 2,000 characters.

Changing a password logs the person out everywhere. Disabling a user cancels their tokens at once.

## 8. Creating the first admin

Nobody can register as an admin. Set these two environment variables before the first start.

Windows PowerShell:

```text
$env:ADMIN_USERNAME = "choose_a_name"
$env:ADMIN_PASSWORD = "choose a long password"
.\mvnw.cmd spring-boot:run
```

Linux and macOS:

```text
ADMIN_USERNAME=choose_a_name ADMIN_PASSWORD='choose a long password' sh mvnw spring-boot:run
```

The admin is created only if the name is free. A normal user with that name is never promoted. Remove the variables after the first start if you use a permanent database.

## 9. Settings

Change these in `src/main/resources/application.properties`, or use the environment variable.

| Setting | Default | Environment variable |
|---|---|---|
| Port | `8080` | `SERVER_PORT` |
| Who can connect | `127.0.0.1` (this computer) | `SERVER_ADDRESS` |
| Database | In memory | `SPRING_DATASOURCE_URL` |
| How long a login lasts | `8h` | `APP_TOKENLIFETIME` |
| Rate limit window | `15m` | `APP_RATELIMIT_WINDOW` |
| Attempts from one address | `20` | `APP_RATELIMIT_PERADDRESS` |
| Attempts on one account from one address | `5` | `APP_RATELIMIT_PERACCOUNT` |

## 10. Adding your own feature

1. Copy the `note` package and rename it.
2. Keep an owner on each record, and include the owner in **every** search.
3. Put limits such as `@NotBlank` and `@Size` on each field people send.
4. Return a small record such as `NoteView`, not the database class.
5. Addresses under `/api/` need a login automatically. For a different rule, edit `SecurityConfig`.
6. If the data is personal, delete it in `AccountController.deleteAccount` too.
7. Write a test in which a second user tries to reach the first user's data.

## 11. Before you go live

- [ ] Use HTTPS, normally through a reverse proxy such as Nginx or Caddy
- [ ] Set `server.forward-headers-strategy=native` only if the app can be reached **only** through that proxy. Without this setting, everyone behind the proxy shares one rate limit. If people can also reach the app directly, they can fake their address.
- [ ] Set a request size limit in the proxy
- [ ] Use a permanent database such as PostgreSQL, with its own limited user
- [ ] Replace `ddl-auto=update` with a migration tool such as Flyway
- [ ] Use a shared store for rate limits if you run more than one server
- [ ] Update Spring Boot, and keep checking for security updates
- [ ] Decide how long logs and accounts are kept
- [ ] Ask someone else to review the security

## 12. Troubleshooting

| Problem | What to do |
|---|---|
| "Java was not found" | Install a Java 21 JDK and open a new window. |
| "release version 21 not supported" | An older Java is being used. Check `java -version` and `JAVA_HOME`. |
| "Port 8080 was already in use" | Close the other app, or set `SERVER_PORT` to `9090`. For the demo, also set `BASE_URL` to `http://localhost:9090`. |
| The first start is slow | Maven is downloading libraries. Later starts are quicker. |
| Accounts are gone after a restart | The sample database is in memory. Set up a permanent one. |
| Always 401 after login | Send `Authorization: Bearer TOKEN`, with one space and no quotes around the token. |
| 429 while testing | Wait for the time in `Retry-After`, or restart the app. |
| "ADMIN_USERNAME must be..." | Follow the rules in the message, or remove both variables. |

## 13. Personal data

| Data | Why | Kept until |
|---|---|---|
| Username and password hash | Login | The account is deleted |
| Token hash and expiry time | Keeping people logged in | Logout, or up to an hour after expiry |
| Notes | The sample feature | The note or account is deleted |
| Network address | Rate limiting, in memory only | About 15 minutes after the first attempt |
| Account number in the log | Finding misuse | You decide |

The app sends nothing to other services. It asks for no email, phone number or real name.

If you use this for real people, you are responsible for a privacy policy, retention periods and the law that applies to you. For Sri Lanka, see the [PDPA Website Checklist](https://github.com/d-keshara/pdpa-website-checklist).

## 14. Updating and removing

**Update Spring Boot:** change the version under `<parent>` in `pom.xml`, then run the tests.

**Remove:** stop the app and delete the folder. Maven keeps downloaded libraries in the `.m2` folder in your user folder, where other Java projects may also use them.

## 15. Support

Open an [issue on GitHub](https://github.com/d-keshara/spring-boot-security-starter/issues) with the version, your system, what you did and the error message. **Never include real passwords, tokens or personal data.**

---

Written by **Dhananjana Keshara (D. Kezara)** · [GitHub](https://github.com/d-keshara) · [Portfolio](https://portfolio.dkezara.com)
