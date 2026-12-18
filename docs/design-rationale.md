# Design rationale

## Why the new rules live at a new URI

The front desk relies on `POST /api/bookings`, which accepts overlapping dates and needs no key. Adding a
`409` or a required header there would change a contract that someone depends on. So the guest feature is
`POST /api/cabins/{cabinId}/bookings`, and the old endpoint behaves exactly as before.

Both endpoints write to the same store. Separate stores would let a guest book a cabin the front desk had
already given away. For the same reason, the `Location` of a new guest booking is `/api/bookings/{id}`: there is one
booking resource, and the cabin's URI is only where a guest books it from.

**The cost:** the front desk can still double-book by hand. Closing that gap means changing its contract,
which is the manager's decision.

## Why an idempotency key

| Option | Why not |
| --- | --- |
| Rely on the overlap check alone | It does stop the duplicate, but the retry gets `409`. The guest is told the cabin is taken when they are the one who booked it |
| Treat identical content as a retry | It is a guess about intent. After a cancellation, it cannot tell a late retry from a guest booking again |
| `PUT` to an id the client chooses | Safe under retry, but the front desk's numeric ids come from the server, so bookings would need a second kind of id |
| **`Idempotency-Key` header** | Chosen. The client states which requests are the same one, and ids stay as they are |

The key is **required**. If it were optional, the client that forgot it would be the one that got no protection.
Keys must be at least 16 characters because all clients share one key space, and short keys such as `1` would collide.

### How one request is handled

`GuestBookingService.book` runs one request at a time:

1. Look up the key. If it is known and the request matches, return the original booking. If the request differs, `422`.
2. `StayQuoter.quote` checks that the cabin exists (`404`), then that the dates make sense and the cabin sleeps the party (`400`, all problems reported together), and prices the stay.
3. `BookingLedger.addIfFree` checks that the nights are free (`409`) and saves the booking, which also records its history.
4. Save the key.

**The key comes first** because the other checks can fail for reasons that do not matter to a retry: the first
attempt now occupies the cabin, midnight has passed since check-in day, or the cabin has been removed.

**There are two locks, because there are two "check, then save" steps.**
- `GuestBookingService.book` is synchronized, so two requests with one key cannot both miss the key and both book.
- `BookingLedger` is the only class that writes bookings, and every write holds its lock. A front-desk change and a
  cancellation of the same booking cannot interleave, so a cancelled booking is never brought back.

The ledger also holds its lock for the free-nights check. Today that changes no outcome: guest bookings already run one
at a time, and the front desk is allowed to overlap anyway. It is kept so the ledger is correct by itself for any
future caller, and the rule stays simple: every booking write holds the lock.

The locks are always taken in the same order (service, then ledger), so they cannot deadlock. Each is held for
microseconds.

**Only successes are remembered.** A refusal changes nothing, so judging it again is safe, and the guest may
succeed if the cabin has since come free.

### State after a retry

Suppose the first request made booking 3 and its response was lost. After the retry, the store still holds
one booking 3, one `CREATED` history entry and one key pointing at that booking. The retry wrote nothing. The client
holds the response it would have had the first time, plus `Idempotent-Replayed: true`.

## How the code is organised

| Layer | Classes | Job |
| --- | --- | --- |
| Controller | `CabinBookingController`, `BookingHistoryController`, `AvailabilityController` | HTTP only: headers, status codes, `Location` |
| Service | `GuestBookingService` | Retry safety: the key check and the decision to replay |
| Service | `BookingLedger` | Conflict detection: the free-nights check and every booking write, under one lock |
| Service | `StayQuoter` | Date rules and pricing, shared by booking and search |
| Web | `GlobalExceptionHandler`, `NewEndpointsExceptionHandler`, `ErrorResponses` | Exceptions to status codes and one error shape; every refusal is logged |
| Repository | `BookingRepository`, `IdempotencyRepository`, `BookingHistoryRepository`, `CabinRepository` | Interfaces, each with an in-memory implementation |

Services depend on the repository interfaces, not on the in-memory classes. Moving to a database means new
implementations of those interfaces; the services do not change.

## Capacity

A guest cannot book a cabin for more people than it sleeps: that is a `400` with `fields.guests`, for example
"must be at most 2, the number Canopy sleeps". Booking and search both ask `Cabin.canSleep`, so a cabin the search
hides can never be booked for that party, and the other way round. The front desk is not limited; its endpoint
behaves as it always has.

## The agreed price at the booking's own URI

`GET /api/bookings/{id}`, the `Location` of a new guest booking, includes the agreed `price`. The field is left out
when no price was agreed, which is every booking the front desk makes, so the front desk receives exactly what it
did before. `ExistingBehaviourTest` checks that a front-desk booking still has exactly its seven original fields.

## Why these status codes

- **`201` for a retry, not `200`.** The client lost the first answer and needs that answer. It can use one code path
  whether or not it retried. The header tells anyone who needs to know the difference.
- **`409` for taken dates.** The request is valid, but the current state of the cabin rules it out. Other dates may work.
- **`422` for a reused key.** It is a bug in the client, not a taken cabin. With `409` for both, an app would tell
  the guest to change dates when that cannot help.
- **`400` with `fields`** lets an app mark the exact input that is wrong. A missing key is reported along with the rest.
- **`404` for an unknown cabin**, because the cabin is part of the URI.

These follow the IETF draft for this header, *The Idempotency-Key HTTP Header Field*
(draft-ietf-httpapi-idempotency-key-header-09, November 2026, an active Internet-Draft, not yet an RFC). Section 2.7
says to answer a missing key with `400` and a key reused with a different payload with `422`. Two deliberate
differences:
- **A request still running is waited for, not refused.** The draft suggests `409` while the original is in progress.
  Here the original holds the lock for microseconds, so waiting costs nothing and gives the client its real answer. A
  `409` would also look exactly like "cabin taken". With a database and slower requests, the draft's `409` would be
  the better choice.
- **The key is a plain token, not a quoted string.** The draft's syntax is a Structured Field String
  (`Idempotency-Key: "abc..."`). This API accepts the unquoted form, which many APIs use, and refuses a quoted key
  with `400`. It follows the draft's advice to publish one key format and check keys before use (Section 5).

## Edge cases to know

- **A replay after a cancellation** gets the original `201`, and its `Location` now returns `404`. The replay
  answers "what did my request do?" (it booked), not "what is the booking now?". The booking is not recreated,
  which is the point: a late retry must not undo a cancellation.
- **A replay must match exactly.** `"Nana Asante "`, with a trailing space, is a different request and gets `422`. A
  genuine retry resends the same bytes, so a changed body means the client built a new request under an old key.

## History

`DELETE /api/bookings/{id}` removes a booking, and the front desk relies on it then returning `404`. That stays.
Alongside it, every create, change and cancellation is appended to a history that has no update or delete
operation. `GET /api/bookings/{id}/history` answers even after a cancellation.

`BookingLedger` writes the history. It is the only class that writes bookings, so the front desk's endpoints
are covered and a future endpoint cannot forget. The repositories only store; the guarantee lives in the service
layer with the lock. The two bookings the lodge already had are recorded as created when the ledger starts.
The history does not say *who* made a change, because the API has no logins.

History is indexed by booking id, so reading one booking's history does not scan the others. Nothing is pruned:
it lasts as long as the application runs, like the bookings themselves. With a database it would be an append-only
table, kept for as long as a stay can still be disputed; that period is the business's decision.

## Errors and logging

- **One error shape, one place.** Both handlers build responses through `ErrorResponses`, which stamps them with the
  injected `Clock` (so tests can pin the time) and logs each refusal at `WARN`: the status, the message and the
  *names* of the fields at fault. The values a guest sent are never logged.
- **Refused bookings are logged** at `INFO` by `BookingLedger`, with the cabin and dates, so a disputed refusal can
  be traced.
- **Which controllers get field-level `400`s for unreadable input** is decided by an annotation,
  `@FieldLevelErrors`, not a list of classes. A new controller opts in by carrying it; the front desk's controllers
  do not, so their answers stay as they were.
- **Guest input is bounded.** `guestName` is at most 100 characters; `phone` is 7 to 20 digits or spaces, optionally
  after `+`. The 20-character cap is intended: it fits an international number written with spaces
  (`+233 27 700 1122`), and the number is stored exactly as sent. The `Idempotency-Key` is 16 to 128 letters, digits,
  `-` or `_`, checked by the controller before the service sees it. The front desk's endpoint keeps its original rules.

## Seasonal pricing

| What seasonal pricing needs | What is already there |
| --- | --- |
| A rate that depends on the dates | `PricingPolicy.priceFor(cabin, stay)` already receives them. `FlatRatePricing` is today's rule |
| A stay that crosses two seasons | `price.lines` is already a list: one line today, one per season later. The response shape does not change |
| Old bookings keeping their price | The price is agreed when booking and stored with it, so later rate changes do not touch it |
| A retry after rates change | It returns the stored booking, so the guest sees the price they were first given |

What remains is one new `PricingPolicy` and somewhere to keep the seasons. `SeasonalPricingTest` swaps in a
two-season policy and gets correct prices from both search and booking, with no change to `src/main`.

If the front desk moves a guest's stay, the agreed price no longer applies and is cleared. The original stays in
history. Whether to re-price automatically is a question for the manager.

## Versioning, error format and lists

- **No new version.** Every change is additive: new URIs, and no field removed, renamed or given a new meaning. Old
  clients keep working without changes. A breaking change would get a `/api/v2/...` URI, with `/api/...` kept until
  the front desk has moved.
- **The existing error shape, not RFC 9457 Problem Details.** The front desk already parses
  `{timestamp, status, error, message, fields}`. A second shape for the new endpoints would mean two kinds of error handling.
- **No pagination on the new lists.** Availability returns at most one entry per cabin, and a booking's history is a
  handful of events. `GET /api/bookings` is unpaginated, but adding pagination would change what the front desk receives.

## The improvement: search for free cabins

`GET /api/availability?checkIn=&checkOut=&guests=` lists the cabins free for those nights that are big enough, with
the total price.

- **For the business:** a `409` on its own is a dead end. Without a search, the guest must guess at cabins and dates, and
  may give up. This turns "that one is taken" into "these two are free".
- **For the client:** one call replaces fetching every cabin and every booking and repeating the overlap rule. It also
  avoids downloading `GET /api/bookings`, which contains other guests' names and phone numbers.
- **It agrees with booking,** because both use the same overlap rule and pricing policy. Seasonal prices will
  appear in search without extra work.

It does not hold a cabin. Someone else can book first, and then booking returns `409`.

In memory, the search looks up each cabin's overlapping bookings in turn, one lookup per cabin. That is cheap for
three cabins in memory, but a database implementation should not copy it: it should be one query for the cabins
with no overlapping booking, not one query per cabin.

## Before production

- **Everything is in memory**, as in the starter. A restart loses bookings, history and keys, so "history is never
  lost" holds only while the application is running. This needs a database before real use.
- **The lock works within one server.** With a database and several servers, the same guarantees come from one
  transaction per booking that locks the cabin's row, plus a unique constraint on the key. A database constraint against
  overlaps would not work while the front desk may double-book. The contract stays the same.
- **Keys are kept forever.** Only a successful booking stores a key, and a key is at most 128 characters, so the
  store grows no faster than bookings are made; a refused request stores nothing. With a database, keys should
  expire after at least 24 hours.
- **There are no logins, so the trust boundary is the network.** Anyone who can reach the API can read bookings
  and history, including names and phone numbers in full, because the front desk needs them. Before guests reach it
  directly, it needs authentication: a guest should see only their own booking, and the history only staff. Phone
  numbers could then be masked for any role that does not need them. Nothing in the contract would change except a
  `401` or `403`.
