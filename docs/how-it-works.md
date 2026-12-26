# How it works

```text
com.dkezara.starter
  config/   SecurityConfig: who may call which address
  auth/     login, tokens, passwords and rate limiting
  user/     accounts, admin pages and the first admin
  note/     sample data that belongs to one person
  error/    turns every error into a safe answer
```

## What happens to a request

1. `TokenFilter` reads the token and looks it up. It says who is calling but refuses nobody.
2. `SecurityConfig` checks the address against the rules. No rule means no access.
3. Spring checks the JSON: required fields, lengths and unknown fields.
4. The controller does the work, always using the user from the token.
5. If anything fails, `ApiErrors` writes a short answer.

## Why random tokens and not JWT

A JWT is signed data that a server can check without a database. The price is that it normally stays valid until it expires, even after logout, unless you add a list of cancelled tokens.

This starter gives out a random 256-bit token and looks it up on each request. Logout, a password change and disabling a user all work at once. The cost is one database search for each request, which is fine for a small app. JWT makes more sense when many separate services must check a login.

## Two kinds of hash

| | Passwords | Tokens |
|---|---|---|
| Method | BCrypt, slow on purpose | SHA-256, fast |
| Reason | People choose guessable passwords, so each guess must be expensive | 256 random bits cannot be guessed, so speed does not help an attacker |

BCrypt reads only 72 bytes. A Sinhala letter takes 3 bytes, so the length is checked in bytes as well as characters.

## Rate limiting

Each attempt is counted **before** the password check. If it were counted after, many requests sent together could all pass.

There are two limits: one for the address, and one for the username and address together. An account is not locked for everyone, because then an attacker could lock out any user on purpose.

## Hiding what exists

- An unknown username gets the same message as a wrong password. The app also does the same slow BCrypt check, because a quick answer would give it away.
- Someone else's note gives 404, not 403. A 403 would confirm that the note exists.
- Registration does reveal that a name is taken. Avoiding that needs email verification, which this starter does not have.

## Why CSRF protection is off

CSRF attacks work because browsers send cookies automatically. This API uses no cookies, and the caller must add the token to each request. **If you change it to use cookies, turn CSRF protection back on.**

## Where should a website keep the token?

JavaScript can read anything in `localStorage`, so a script injected into your page could steal a token kept there. Keeping it in memory is safer but loses it on refresh. For a browser-only app, an `HttpOnly` cookie session with CSRF protection is often the better choice.

## Tests

Most tests check that something is **refused**: another person's note, a cancelled token, a normal user on an admin page. A missing check does not break anything visible, so only a test like this will show it.
