---
name: Membership History
description: Release 5.2.0, every time a title is given is kept and can be read.
tags:
  - agents/history
date: 2027-01-02
---

# Membership History

- `membership_history` replaces `archived_memberships`: one row for each time, with who gave it, when it should end, when it ended and why. Old archives are not read.
- `MCMembershipProvider.membershipHistory` and `membershipCounts`, `/membership history`, `/membership received` and `/membership title history`, and three AI tools, each with its own permission.
- `IMembershipDatabase.archiveMembership` is now `revokeMembership`, and `addOrUpdateMembership` takes who gives it.
- Central storage needs server-axum 1.15.0.
