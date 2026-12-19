---
name: writing-guide
description: >-
  Apply shared writing principles to text and conversation. Consult the detailed
  reference when editing, reviewing, or preparing a deliverable that needs its
  language, notation, or formatting conventions.
license: MIT
metadata:
  internal: true
---

# Writing Guide

Write for the reader's immediate goal. State the result or main point first,
then add only the context needed to understand or act on it.

Apply this skill's shared principles to every response and deliverable.
Use [the detailed writing reference](references/document-style.md) for explicit
editorial reviews and when a deliverable depends on its conventions, such as
menu paths, technical notation, or units. For routine questions, acknowledgments,
and status updates, use the shared principles without loading the reference
unless the request needs a specific convention.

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
