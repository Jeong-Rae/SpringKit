<!--  Zvec-Grep -->
# ZG Search Rules

Use `zg` for workspace content search.

## Choose a Route

Start with the route that matches what you know. Use `--rg` for exact or exhaustive work. Use the default route when wording or location is unknown, or when the answer depends on relationships across files.

| Intent | Command |
| --- | --- |
| Find every literal, identifier, or regex occurrence | `zg query --rg ...` |
| Rank known terms by relevance | `zg query --fts "<terms>"` |
| Discover by meaning, relationship, or unknown location | `zg query "<question>"` |

## Narrow the Workspace

Narrow paths or file types before increasing the result limit. Exclude unrelated generated files and directories.

| Option | Use |
| --- | --- |
| `-g`, `--glob`, `--iglob` | Include or exclude paths |
| `-t`, `--type` | Include file types |
| `-T`, `--type-not` | Exclude file types |

```sh
# Verify an exact item after semantic discovery
zg query --rg -n -F "AuthService" src

# Search Kotlin files and exclude generated files
zg query "authentication flow" -t kt -g "!src/generated/**"
```

# Fallback Exceptions

| Situation | Action |
| --- | --- |
| `zg` is unavailable or fails | Use the narrowest fallback and state why briefly |
| The index is missing and exact search is sufficient | Continue with `zg query --rg ...` |
| Indexed retrieval is required | Report that `zg index` is needed and request approval |
| Index or model changes, remote models, or remote transfer | Act only with explicit user approval |

Use `rg`, `grep`, or `git grep` only as a fallback. Ordinary file tools are allowed for reading, listing, or checking known paths. Do not run `zg status` before every search. Use `--refresh wait` only when the latest changes are required. Prefer local models and local indexes.
<!-- Zvec-Grep -->
