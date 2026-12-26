# 2. Name the App Mochifolium

Date: 2026-12-27

## Status

Accepted

## Context

The app was built under the working name "Book Reader".
That name describes any app of its kind, so it cannot be searched for or told apart from others.

A name had to be chosen before publishing, because Android identifies an app by an application ID that cannot be changed after release, and that ID contains the name.
The name should be unlikely to be in use already, be easy to say, and relate to books.
The author wanted it to come from taxonomy or systematics.

## Alternatives Considered

### Option 1: An existing term from taxonomy

A word used as it is, such as "Clade" (an ancestor with all its descendants), "Stemma" (the family tree of a manuscript), or "Folium" (Latin for leaf).

#### Pros

- The word already carries a meaning that suits the app, as "Clade" does for a folder with everything in it

#### Cons

- Short existing words are likely to be taken by other apps
- Some are easily misunderstood: "Clade" resembles "Claude", and "Stemma" sounds like the Japanese slang for covert advertising

### Option 2: The author's handle in the form of a taxon name

"Omochiceae", which adds two letters to "Omochice" and ends in "-eae", the ending of a plant tribe.

#### Pros

- It is unlikely to be in use, and the wordplay is exact

#### Cons

- The pronunciation is unclear, so it is hard to pass on by word of mouth

### Option 3: A coined genus name

"Mochifolium", which joins "mochi", taken from the author's handle, with the Latin "folium", in the same way as the clover genus _Trifolium_.

#### Pros

- It is unlikely to be in use, because it is coined
- "Folium" means both a leaf and a sheet of a book
- It can be read aloud without hesitation

#### Cons

- It does not say that the app is for reading books

## Decision

We will name the app Mochifolium.

### 1. The name is a coined genus name

The name is written "Mochifolium" and read "モチフォリウム" in Japanese.

#### Rationale

It is the only option that is distinctive, easy to pronounce, and connected to books at the same time.
A web search made before the application ID was changed found no app or other use of the word.

### 2. The same name is used everywhere

The displayed name, the application ID, the repository, and the source code all use Mochifolium, and the working name is dropped.

#### Rationale

The application ID cannot follow a later rename, so it has to be right from the first release.
Keeping the working name in the source would leave two names for one thing.

### Not Decided Here

- The app icon: decided when the icon is designed
- Trademark registration, and a search of trademark databases: decided before the app is distributed in a store

## Consequences

### Positive

- Easy to find: a search for the name is not buried under unrelated apps
- Room for a visual identity: a leaf and mochi both suggest images for an icon

### Negative

- The purpose is not obvious: someone who sees only the name cannot tell that it is a reading app
- Existing installs do not carry over: Android treats the new application ID as a different app, so the shelf starts empty

### Mitigations

- The description next to the name says that the app reads EPUB and PDF
- The change was made before the first release, so only development installs are affected

## References

- [1. One Fast Shelf for EPUB and PDF](0001-one-fast-shelf-for-epub-and-pdf.md)
