# Spring Boot Security Starter

[![Tests](https://github.com/d-keshara/spring-boot-security-starter/actions/workflows/tests.yml/badge.svg)](https://github.com/d-keshara/spring-boot-security-starter/actions/workflows/tests.yml)

A small Spring Boot API with secure defaults, to learn from or build on. It has login, roles, input checks, rate limiting and safe error messages, with tests for what must be **refused** as well as what is allowed.

The sample feature is a private note list. Replace it with your own.

## Example

With the app running, `Try It.bat` calls it with made-up users:

```text
OK   401  Nobody is logged in, so the account page is refused
OK   201  Nimal registers
OK   201  Kamala registers
OK   400  Someone tries to register as an admin
OK   200  Nimal logs in
OK   201  Nimal saves a note
OK   200  Nimal reads it
OK   404  Kamala tries to read it
OK   403  Nimal tries to open the admin page
OK   204  Nimal logs out
OK   401  The old token no longer works
OK   401  Five wrong passwords are refused
OK   429  The sixth try is blocked for a while
```

## Use it

You need a Java 21 JDK. Maven is downloaded for you the first time.

```text
git clone https://github.com/d-keshara/spring-boot-security-starter.git
cd spring-boot-security-starter
```

**Windows:** double-click `Start.bat`. When it says `Started StarterApplication`, double-click `Try It.bat`. Close the Start window to stop the app.

**Linux and macOS:** run `sh mvnw spring-boot:run`, then follow the `curl` examples in the [manual](docs/manual.md#5-quick-start-with-curl).

The app runs at `http://localhost:8080` and only your own computer can reach it.

## What it protects against

| Risk | What the starter does |
|---|---|
| Stolen database | Passwords are stored with BCrypt, and tokens only as hashes |
| Password guessing | Limits attempts for each address, and for each account from an address |
| Finding real usernames at login | Same answer, and the same slow password check, for unknown users |
| Reading other people's data | Every note search includes the owner |
| Making yourself an admin | Unknown fields such as `role` are refused |
| Stolen login token | Tokens expire, and logout or a password change cancels them |
| A forgotten access rule | Any address without a rule is refused |
| Leaking details in errors | The caller gets an error number and the details stay in the log |
| Default passwords | There are none |

## Limitations

- It is a starting point, not a finished or audited product. Get a security review before real use.
- It does not have email verification, password reset, two-factor login or a check for commonly leaked passwords. For these, consider [Keycloak](https://www.keycloak.org/) or another established identity provider.
- It serves plain HTTP. Put it behind HTTPS before other computers use it.
- The sample database is in memory, so all data is deleted when the app stops.
- Rate limits are kept in memory for one server. They slow guessing but do not stop an attack from many addresses.
- Registration shows whether a username is taken.
- It does not limit the total size of a request. Set that limit in your proxy.

## Documentation

- [User manual](docs/manual.md): setup, all addresses, settings, going live and troubleshooting
- [How it works](docs/how-it-works.md): the design and the reasons behind it
- [Changelog](CHANGELOG.md)

## Tests

```text
sh mvnw test
```

On Windows, use `.\mvnw.cmd test`. The tests start the whole app and use made-up users.

## Author and licence

Made by [Dhananjana Keshara (D. Kezara)](https://github.com/d-keshara). Released under the [MIT License](LICENSE).

The Maven wrapper files (`mvnw` and `mvnw.cmd`) are from the Apache Maven project under the Apache License 2.0.
