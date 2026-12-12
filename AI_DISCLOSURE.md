# AI disclosure

I use AI as a programming assistant, and I want that to be stated clearly.

## What I do
- Design the mod: what it does, how it should behave, and the trade-offs (see [DESIGN.md](DESIGN.md)).
- Define the requirements and acceptance criteria for every feature and fix.
- Test it on my server (Cobblemon / Cobbleverse, Minecraft 1.21.1) and report what fails.
- Review the changes before they are built and released.
- Write code myself. I wrote a lot of the code by hand; much of it was later corrected, cleaned up or rewritten
  with Claude's help, so the current files mix my code and AI-written code and I can't point to exact lines that
  are only mine.

## What the AI does
Claude (Anthropic's model, used through Claude Code) assists me by writing, cleaning up and refactoring code from my
specifications and test results, and by running builds and automated tests (GameTests, self-tests, development servers).
A large part of the code in this repository was written by Claude. Commits where Claude contributed carry a
`Co-Authored-By: Claude ...` trailer, so the history shows it.

## Git history
This repository was put under git on 2026-12-12 from work that already existed on my computer. To make it easier to read, that import was split into several commits by area (build, features, resources, docs). All of them carry the real date of the import; the earlier development history was not tracked in git and is not reconstructed.
