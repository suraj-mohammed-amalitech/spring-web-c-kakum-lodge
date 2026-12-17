# API design note: book a cabin

One page, for review before the feature is built.

## Resource model

A guest booking is a **booking**, the same resource the front desk already uses, in the same store.
A guest's booking therefore shows up at the front desk, and a front-desk booking blocks a guest.
What is new is a *safe way to create one*, a *history* for each booking, and a *search for free cabins*.

| Verb and URI | Purpose | Success | Errors |
| --- | --- | --- | --- |
| `POST /api/cabins/{cabinId}/bookings` | Book this cabin. Requires an `Idempotency-Key` header | `201`, `Location: /api/bookings/{id}` | `400` `404` `409` `422` |
| `GET /api/bookings/{id}/history` | Every recorded state of a booking, including after it is cancelled | `200` | `400` `404` |
| `GET /api/availability?checkIn=&checkOut=&guests=` | Cabins free for those dates, with the price (the improvement) | `200` | `400` |

All existing `/api/cabins` and `/api/bookings` endpoints keep their behaviour, **including**
`POST /api/bookings`, which still accepts overlapping dates and needs no key. Adding a `409` or a required
header there would break the front desk, so the new rules live at a new URI.

## Request and response

```http
POST /api/cabins/3/bookings
Idempotency-Key: example-booking-attempt

{"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":5,"guestName":"Nana Asante","phone":"0277001122"}
```
```http
201 Created
Location: http://host/api/bookings/3

{"id":3,"cabinId":3,"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":5,"guestName":"Nana Asante",
 "phone":"0277001122",
 "price":{"total":3600.00,"lines":[{"from":"2027-01-08","to":"2027-01-11","nights":3,"nightlyRate":1200.00,"subtotal":3600.00}]}}
```

The guest is charged for nights, so a stay covers `[checkIn, checkOut)`: one guest may arrive on the day
another leaves. Two stays overlap when `newCheckIn < existingCheckOut` and `existingCheckIn < newCheckOut`.

## Status codes

| Code | Meaning | What the client should do |
| --- | --- | --- |
| `201` | Booked. Also returned, unchanged, for a retry | Show the confirmation |
| `400` | Malformed: missing key, bad or past dates, missing fields. `fields` says which | Fix the input |
| `404` | No such cabin | Pick another cabin |
| `409` | Valid request, but the cabin is taken for some of those nights | Pick other dates or another cabin |
| `422` | This key already made a *different* booking | Client bug: use a new key for a new booking |

Errors use the existing shape: `{timestamp, status, error, message, fields}`.

## What happens when the same request is sent twice

The client generates one key (a UUID) per booking the guest is trying to make, and reuses it on every retry.

| Second request | Result | Bookings stored |
| --- | --- | --- |
| Same key, same body | Original `201`, `Location` and body again, plus `Idempotent-Replayed: true` | 1 |
| Same key, same body, while the first is still running | Waits for the first, then as above | 1 |
| Same key, different body or cabin | `422` | 1 |
| Same key, after the first was **refused** (`4xx`) | Judged afresh: a refusal stores nothing and does not use up the key | 0, or 1 if it now succeeds |
| Same key, after the booking was changed or cancelled | Original `201` again; the booking is **not** recreated. `GET` the `Location` for the current state | unchanged |
| **New** key, same dates | `409`: it is a new request for a cabin now taken | 1 |

The key is looked up **before** any other check. Otherwise a retry would collide with the booking its own
first attempt made and get a false `409`.

## Questions for the reviewer

1. Is replaying `201` (rather than `200`) right for a retry? The argument for it is in the rationale.
2. Should the front desk move to the new endpoint later? Until then it can still double-book by hand.
3. How long should keys be kept once there is a database? Proposal: at least 24 hours.
