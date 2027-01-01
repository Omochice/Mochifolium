# 4. Keep the Rules of Each Feature Free of Android

Date: 2027-01-01

## Status

Accepted

## Context

The code was grouped partly by technique, such as data and network, and partly by feature, such as the reader.
As network storage and the table of contents were added, the rules of the app spread over these groups and mixed with the code that talks to Android.
The rule that a book whose file is gone is hidden rather than deleted sat next to the database, and the order of the work done at startup sat in the code of a screen.
A book was passed around in the form in which the database stores it, so the covers, the reader, and network storage all depended on the database.

This made the rules hard to work on by themselves.
About two thirds of the test classes needed a simulated Android, including some for rules that have nothing to do with it.
A test limited which groups could use each other, but nothing limited where Android could be used, and two screens reached back into the code that assembles the whole app without the test noticing.

We want knowledge of Android to be confined to as little code as possible, so that a rule can be read, changed, and tested on its own.
The app is small, so the structure also has to cost less than the trouble it prevents.

## Alternatives Considered

### Option 1: Packages, with the boundaries checked by a test

All code stays in one module, and each feature has a package for its rules and one for the code that talks to Android.

#### Pros

- The build does not change, and it can be split further later

#### Cons

- Android can still be used in the rules, and nobody notices until the tests run

### Option 2: One module per feature

The compiler keeps the features apart.

#### Pros

- A feature cannot use another one by accident

#### Cons

- Every feature has a screen or reads files, so every module knows Android
- The features share one database, which has no natural place in any of them

### Option 3: One module for the rules of all features

The rules move to a module that is built without Android, and everything else stays where it is.

#### Pros

- Using Android in a rule does not compile

#### Cons

- The code of one feature is split between two modules
- The compiler does not keep the features apart inside either module

## Decision

We will divide the app by feature, and keep the rules of every feature in one module that cannot see Android.
This follows the hexagonal architecture, also known as ports and adapters.

### 1. Features know the book, but not each other

There are four features: the book, the shelf, the reader, and network storage.
The last three know the book and never each other, and the book holds only what more than one of them uses.
When a feature needs something another one can do, as the shelf needs covers that only the reader can draw, it states the need, and the code that assembles the app connects the two.
That code knows every feature, and no feature knows it.

#### Rationale

Grouped by technique, network storage alone was spread over three places.
Letting the shelf own the book would save one feature, but the reader and network storage would then depend on the shelf.
Giving each feature its own form of a book would separate them further, at the price of converting the same stored book again and again.

### 2. The rules are in a module without Android

A rule is anything that would still hold with another screen, another database, or another library, such as hiding a book whose file is gone.
Screens, the database, access to files, and the connection to network storage stay outside that module.
They know the rules, and the rules do not know them.

#### Rationale

Only this option narrows where Android can be used, and it reports a mistake while the code is being written.
The boundaries between features are left to a test, because more modules would add work to the build without narrowing Android any further.

### 3. Interfaces stand only where the rules reach out

When a rule needs something from outside, such as the stored books or the files in a folder, its feature declares an interface for exactly that, and the code outside implements it.
The code behind the interface only carries out the request, and every decision stays with the rule.
Screens call the rules directly.

#### Rationale

On the way out, an interface is what lets a rule run without Android.
On the way in, it would have a single implementation and protect nothing.
An interface that covered a whole rule would push that rule out into the database code.

### 4. The library that displays books stays at the edge of the reader

The screens of the reader use the library as it is.
The rules, including the one for the reading position, use forms of our own.

#### Rationale

The library is made for Android, so using it in a rule would bring Android along.
Hiding it completely would make it easier to replace, but the reading screen is built out of its parts, so most of them would have to be wrapped.

### Not Decided Here

- A module for each feature: a separate ADR if the app grows enough to need it
- Running the app on platforms other than Android: a separate ADR if it is wanted

## Consequences

### Positive

- Rules can be tested on their own: neither a device nor a simulated Android is needed
- Changes stay outside: another version of Android, another database, or another library does not reach the rules
- A feature is easier to find: its name leads to its code

### Negative

- A feature is in two places: its rules are in one module and its screens in the other
- There is more code: a book has to be converted between the form that is stored and the form that the rules use
- The features are less protected than the rules: using another feature compiles, and only a test reports it
- The rules do without the tools of Android: even small ones, such as its log and its handling of addresses, are out of reach

### Mitigations

- Both parts of a feature carry the same name, so one leads to the other
- The conversion is done in one place beside the database, and the rules never see the stored form
- The test runs for every change, and a feature that uses another one, or the code that assembles the app, makes it fail
- The standard library covers most of what the rules need, and a rule can ask the code outside for the rest through an interface

## References

- [1. One Fast Shelf for EPUB and PDF](0001-one-fast-shelf-for-epub-and-pdf.md)
- [3. Read Books on Network Storage Through SMB](0003-read-books-on-network-storage-through-smb.md)
- [Hexagonal architecture](https://alistair.cockburn.us/hexagonal-architecture) by Alistair Cockburn
