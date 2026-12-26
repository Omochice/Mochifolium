# 0. Record Architecture Decisions

Date: 2026-12-27

## Status

Accepted

## Context

The code shows what was chosen, but not why, or which directions were turned down.
Records can keep those reasons, but only if they share a form and a level of detail.
Otherwise they go stale with the next change, or bury the decisions that matter under small ones.

## Decision

We will record decisions as Architecture Decision Records, kept in the repository next to the code.

### 1. Why we write: to keep the reasons

A record is written for a future reader who was not there when the decision was made, including the author after the details are forgotten.
It lets that reader judge whether the reasons still hold before changing the decision.

#### Rationale

Without the reasons, a reader can only keep a decision out of caution or undo it without knowing what it protected.

### 2. How we write: the situation, the decision, and its cost

- Context states what actually happened in this project that made a decision necessary, not a general or imagined problem.
- Alternatives Considered lists the options that were really evaluated, and is left out when there were none.
- Decision states what we will do, with a rationale that says why it was chosen instead of describing it again, and names what is still undecided.
- Consequences include the real drawbacks, each contained by a mitigation.

A record can be understood without any other source, and is written in plain English prose.
It is written once the decision is made, and its body is not changed afterwards.
When the decision changes, a new record replaces it, and only the status of the old one is updated.

#### Rationale

A decision that lists no drawbacks gives the reader nothing to weigh when the situation changes.
Editing a record in place would keep the current answer but lose the reasoning that led to it.

### 3. Granularity: large decisions, one per record

Records are for decisions that shape the app as a whole, such as its architecture, its concept, or a technology that much of the code depends on.
Details do not get a record, even when there is a reason behind them.
The reason for a single change goes in its commit message, and the reason for a piece of code in a comment beside it.

Each record holds one decision and stays at the level of policy.
If replacing the mechanism with another one would force the record to be rewritten, the record is too detailed.
For example, "showing the shelf never requires opening a book" belongs in a record, while the class that loads the covers does not.

#### Rationale

Large decisions are costly to reverse and their reasons are spread over the whole code, while the reason for a detail is most useful right next to it.
One decision per record means that changing it does not reopen the others.
A record that is not changed afterwards has to be free of details that change more often than the decision does.

### Not Decided Here

Nothing.

## Consequences

### Positive

- Decisions can be questioned fairly: the original situation and the rejected options are at hand
- Records stay valid for longer: a change of implementation does not make them wrong

### Negative

- Extra writing: putting a decision and its drawbacks into words takes time
- The boundary is a judgment: whether a decision is large enough for a record is not always clear
- Records can fall behind: code can change without anyone noticing that it contradicts a record

### Mitigations

- Details stay in commit messages and comments, so only a few decisions need the effort
- A decision that turns out to be larger than expected can still get a record later
- A change that contradicts a record comes with a new record that replaces it

## References

- [Documenting Architecture Decisions](https://www.cognitect.com/blog/2011/11/15/documenting-architecture-decisions) by Michael Nygard
