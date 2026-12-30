# 3. Read Books on Network Storage Through SMB

Date: 2026-12-31

## Status

Accepted

## Context

The shelf only holds books that Android's file picker can reach, which in practice means files on the device.
We keep books on a network-attached storage (NAS), so reading one of them meant copying it to the device by hand first.
That splits the library in two places again, which is what [1. One Fast Shelf for EPUB and PDF](0001-one-fast-shelf-for-epub-and-pdf.md) set out to end, and that record left network storage to a later one.

Network storage pulls against the speed that record asks for.
It is slower than the device, it can be asleep or out of reach, and we also read away from home, where the connection is slower still.
Showing the shelf and turning pages must not wait for it.

## Alternatives Considered

### Option 1: Leave the connection to another app

Another app presents the storage to Android's file picker, and Mochifolium reads it like any other folder.

#### Pros

- Mochifolium needs no network code, no login screen, and no stored password

#### Cons

- A second app has to be installed and set up before the first book can be read
- How fast books arrive, and what happens when the connection drops, is out of Mochifolium's hands

### Option 2: Connect through WebDAV

Mochifolium connects to the storage over HTTP.

#### Pros

- It needs fewer additional libraries than SMB

#### Cons

- It usually has to be installed on the storage separately, and needs a certificate to be encrypted

### Option 3: Connect through SMB

Mochifolium connects to the shared folders in the same way as a desktop computer does.

#### Pros

- Shared folders that already exist can be used as they are

#### Cons

- The protocol is complex, so the app depends on a large library for it
- The library was reported to be slow on Android

## Decision

We will let the shelf hold folders on network storage next to folders on the device, and connect to them through SMB from within the app.

### 1. One shelf, whatever the storage

The shelf, the covers, and the reader do not know where a book is stored.
Each kind of storage answers the same questions: which books a folder holds, whether a book can be opened right away, and how to get it as a file.
What the reader sees follows from the answers, so a book is marked because it cannot be opened right away, not because it is on a network.

#### Rationale

A separate area for network books would have been simpler to add, but it would be a second shelf.
Keeping the difference behind the same questions also means that another kind of storage does not change the shelf.

### 2. SMB is the first way to connect

The app contains the SMB connection itself, and the protections that the current version of the protocol offers against tampering stay on.

#### Rationale

SMB needs the least preparation on the side of the storage, and speed was the only open doubt about it.
We settled that doubt with a trial on an Android tablet: with the platform's own cryptography and several reads at a time, SMB was more than twice as fast as with the library's defaults, and fast enough to open a large book within seconds.
Turning the protections off was faster still, but the gain was too small to accept that a book could be altered on its way unnoticed.
WebDAV was not measured, because SMB was fast enough.

### 3. A book is downloaded whole before it is opened

The first opening waits for the download, shows its progress, and can be cancelled.
After that the book is read from the device, even when the storage is out of reach, until its copy is removed.

#### Rationale

Reading over the connection would save space, but every page could then stall, and a dropped connection would interrupt the reading.
One wait at a predictable moment is easier to accept than many small ones.

### 4. Downloaded copies take up a bounded amount of space

When the copies exceed 5 GB, the ones left unopened for the longest are removed, but never the book being read.
The book itself stays on the shelf with its reading position.

#### Rationale

Removing copies only by hand would add a chore, and leaving it to the system could take away the book being read.
The limit is large enough to keep a number of PDFs full of images, so that they are not downloaded again and again.

### 5. The storage is contacted only when it is needed

Folders are checked for changes in the background when the app starts, after the shelf is already shown.
A cover appears once its book has been downloaded for reading.

#### Rationale

A cover is inside its book, so collecting all covers in advance would mean downloading the whole library once.

### 6. The app only reads, and keeps the password on the device

Nothing on the storage is changed.
The password is stored encrypted and is left out of backups.

#### Rationale

Asking for the password every time would rule out checking the folders in the background.
A password in a backup would leave the device together with everything else in it.

### Not Decided Here

- Other ways to connect, such as WebDAV or SFTP: a separate ADR if one is wanted
- Downloading books ahead of time for reading away from home: a separate ADR if it is wanted

## Consequences

### Positive

- One place to look: books on the storage appear on the same shelf without being copied by hand
- Reading is as fast as before: once downloaded, a book on the storage is no different from one on the device
- Other storage can follow: a new kind only has to answer the questions the shelf asks

### Negative

- The first opening is slow: a large book or a slow connection means a wait
- Many books have no cover: a folder just added shows only titles
- The app holds a password: it did not have to protect any secret before
- The app needs network access: it now asks for permission to reach the local network where Android requires it
- The app grows: it depends on a large library for a complex protocol

### Mitigations

- The progress is shown and the wait can be cancelled, and it comes back only when the copy was removed or the book changed
- Books that still have to be downloaded are marked on the shelf, so the reader knows which ones open right away
- The password is unusable outside the device, and after moving to another one only the password has to be entered again
- The permission is asked for only when network storage is being added, so readers who do not use it are never asked
- The library stays behind the questions the shelf asks, so replacing it does not reach the shelf or the reader

## References

- [1. One Fast Shelf for EPUB and PDF](0001-one-fast-shelf-for-epub-and-pdf.md)
- [Local network permission](https://developer.android.com/privacy-and-security/local-network-permission) in the Android documentation
