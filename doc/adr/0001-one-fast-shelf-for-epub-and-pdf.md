# 1. One Fast Shelf for EPUB and PDF

Date: 2026-12-27

## Status

Accepted

## Context

The author reads both EPUB and PDF books on Android.
None of the reading apps the author had used offered both formats on one shelf with the same reading experience, so the books were split between apps.
Those apps were also slow, whether starting up, showing the shelf, or displaying pages.

Building a new app only makes sense if it stays better at these two points than what already exists.
That needs a stated concept, because every added feature can make the app slower or pull the two formats apart again.

## Decision

We will build a reading app that puts EPUB and PDF books on one shelf and stays fast.

### 1. EPUB and PDF are equals

Both formats share one shelf, are added in the same way, and resume where the reader left off.
A feature is designed for both formats, and a difference between them is accepted only where the format itself forces it.

#### Rationale

The split between formats is the problem this app exists to solve.
Treating one format as an extra would bring that split back inside a single app.

### 2. Speed comes before features

A feature that would make starting the app, showing the shelf, or turning to the text noticeably slower is reworked or left out.
In particular, showing the shelf never requires opening a book.

#### Rationale

Slowness builds up from many additions that each look harmless, so it has to be a reason to refuse a feature and not something to repair later.
Opening books to draw the shelf would make it slower with every book added.

### 3. The author's own reading comes first

The app is made for the way its author reads.
Requests from others are welcome when they fit that, and are declined when they do not.

#### Rationale

Serving every reader leads to more settings and more formats, which works against both decisions above.

### 4. No sync between devices, and no store

The app reads files the reader already has.
It does not sync the shelf or reading positions between devices, and it does not sell, search for, or recommend books.

#### Rationale

Sync needs accounts or a server, and a store needs a catalog, and both have to be maintained without making reading any faster or more uniform.

### Not Decided Here

- Books on network storage: a separate ADR when that work starts
- Right-to-left books and vertical writing: a separate ADR when that work starts
- Paged display besides vertical scrolling: a separate ADR if it is wanted
- Books protected by DRM: a separate ADR if they are wanted
- Formats other than EPUB and PDF: a separate ADR if they are wanted

## Consequences

### Positive

- One place to look: every book is on the same shelf, whatever its format
- A clear way to choose: a proposed feature can be checked against speed and against both formats

### Negative

- Reading on several devices is inconvenient: each device has its own shelf and its own reading positions
- Some useful features will be missing: anything that costs speed or does not suit the author's reading is turned down
- Features take more work: each one has to be considered for two formats that differ greatly

### Mitigations

- A whole folder of books can be added at once, which shortens setting up another device, although reading positions still start over
- The source is published under a license that allows others to change the app to suit themselves
- Both formats are opened and tracked through one common path, so most features need to be built only once
