---
name: writing-guide
description: >-
  These writing guidelines apply whenever producing any text-based content or responding in conversation.

  This document defines the project-wide voice and tone to ensure consistency across all communication. Regardless of whether the content is intended for internal or external use, this document must always be reviewed and followed before writing.

  Its methodology applies to all forms of written communication, including commits, pull requests, comments, technical documentation, emails, and agent chats.
license: MIT
metadata:
  internal: true
---

# Writing Guide

Write for the reader's immediate goal. State the result or main point first,
then add only the context needed to understand or act on it.

Before writing, editing, or reviewing text-based content or responding in
conversation, read
[references/document-style.md](references/document-style.md). Apply the rules
that match the language and format of the finished text.

## Shared Principles

- Develop one main idea per paragraph. Keep sentences short enough to read once.
- Keep the subjects, objects, particles, and endings needed to convey meaning.
- Avoid strings of nouns. Use particles and predicates to make relationships
  explicit.
- Prefer literal wording for ordinary ideas instead of replacing it with
  metaphors.
- Do not connect separate judgments with commas or em dashes. State the
  relationship explicitly or split the sentence.
- Do not overstate conclusions beyond what was verified. Distinguish results,
  limitations, and unresolved issues.
- Remove words, sentences, and conclusions that do not change the meaning.
- Prefer familiar Korean words. Keep proper nouns and code identifiers in their
  original form when translation would reduce precision.
- Explain unfamiliar domain terms at first use instead of assuming shared
  context.
- Use a respectful, neutral tone. Do not pressure the reader or create fear to
  induce an action.
- Make the next action and its expected result clear when the reader must make a
  decision or perform a procedure.
- Use headings, lists, tables, and emphasis only when they make the relationship
  or sequence easier to understand.

The user's requested tone and deliverable format take precedence over these
defaults. Preserve mandatory formats and authorization boundaries defined by `$workflow`
and project-wide instructions.

## Deliverables

### Responses

Lead with the outcome. Use concise paragraphs and the minimum formatting needed
for comprehension. Report blockers with the evidence and the next required
decision.

### Commits and Pull Requests

Follow the title, footer, branch, and authorization rules in `$workflow`. Write title descriptions and bodies in Korean. In a pull request
body, focus on what changed, why it changed, and how the change was verified.
