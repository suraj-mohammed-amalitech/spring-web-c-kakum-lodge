# Test note

Run everything with `mvn verify`: 125 tests, including the 14 original ones. Those were reformatted to Google
Java Style with explicit imports; every request and assertion in them is unchanged.

`mvn verify` fails unless:
- every line and branch is covered (JaCoCo; the latest run is 357 of 357 lines and 54 of 54 branches);
- the code is formatted to Google Java Style (Spotless).

`LodgeApiApplication` is excluded from coverage: it only starts Spring, and the tests start the application themselves.

## Covered

| Test class | What it shows |
| --- | --- |
| `BookCabinApiTest` | Booking over HTTP: `201` and `Location`; a retry gives the same answer and leaves one booking; `422` for each way a key can be misused; `409` for each kind of overlap; back-to-back stays allowed; a party bigger than the cabin refused, a full cabin allowed; the agreed price at the booking's URI, kept when the front desk changes only the contact details and dropped when it moves the stay; `404`; `400` with the field named, including a guest name that is too long and a phone that is not a number; error timestamps come from the application's clock |
| `BookingConcurrencyTest` | 32 simultaneous calls make one booking, both with one shared key and with 32 different keys. Each case runs 20 times |
| `BookingHistoryApiTest` | A cancelled stay can be reconstructed; the agreed price survives a rate change, and is dropped when the stay moves |
| `BookingLedgerTest` | The ledger records the existing bookings, changes and cancellations in the history; a cancellation sent during a change waits for it (the test sees the thread blocked on the lock, using latches, no sleeps) and is not undone by it |
| `SeasonalPricingTest` | A seasonal policy plugs in without changing application code |
| `AvailabilityApiTest` | Booked and too-small cabins are left out; prices; each invalid parameter |
| `ExistingBehaviourTest` | Front-desk behaviour the original tests did not pin down, including that it can still double-book and overfill a cabin, and that its bookings keep exactly their seven fields |
| `OpenApiSpecTest` | `docs/openapi.json` is the same as the spec the running API serves, compared path by path and schema by schema, so a failure names each endpoint that differs. It only reads the file. `OpenApiSpecWriter` rewrites it; it runs only with `mvn test -Pupdate-openapi`, and skips itself if run any other way |

Coverage only shows that code ran, so the retry tests were also checked by breaking the code on purpose. Each break
below made tests fail; the restored code passes.

| Deliberate break | Caught by |
| --- | --- |
| `GuestBookingService.book` not synchronized | `BookingConcurrencyTest` (same key) |
| The key never saved | `BookCabinApiTest` (retry tests and `422`), `BookingConcurrencyTest` |
| `BookingLedger.update` and `cancel` not synchronized | `BookingLedgerTest` |
| Both `book` and `addIfFree` not synchronized | `BookingConcurrencyTest` (different keys too) |
| `BookingLedger.addIfFree` alone not synchronized | **Not caught.** Today the service lock already serializes guest bookings; see the rationale |

## Not covered

- **Restarts.** Storage is in memory, so a retry after a restart makes a new booking. The first one is lost too.
- **More than one server.** The lock is inside one process.
- **A front-desk write racing a guest booking.** Both go through `BookingLedger`'s lock, but no test runs them together.
- **Mutation testing.** PIT was not run; the deliberate breaks above stand in for it.
- **A real dropped connection.** The tests send the request again; they do not cut the network.
- **A cabin deleted at the same moment it is booked.** Cabin changes do not take the booking lock.
- **Load, and security.** There are no performance tests, and the API has no logins to test.
- **Growth.** History and keys are never pruned; nothing tests memory use over a long run.
- **Test speed.** The API tests restart Spring after each test (`@DirtiesContext`), as the original tests did,
  because the in-memory stores have no reset. Adding a reset only for tests would put test code into the
  application, so the slower runs were accepted.
- **The spec against every response.** `OpenApiSpecTest` proves the file matches the generated spec, not that every
  response matches its schema. One known gap: on the *existing* endpoints, a body that is not JSON or an id that is not
  a number still gets Spring's default `400` body, which the spec does not describe.
