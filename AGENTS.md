# Farol Backend Repository Instructions

## Codex context and Skills
Before any Farol task, read .agents/skills/farol-project-context/SKILL.md in full, then .agents/skills/farol-backend/SKILL.md. The project context is the primary reference for shared product decisions; the backend Skill adds implementation guidance.

Hierarchy: environment and this AGENTS.md -> farol-project-context -> farol-backend -> relevant methodology Skills. A complementary or technical Skill cannot silently change an approved product rule. Report conflicts with file paths and passages, follow approved context, and ask the team about unresolved product decisions.

Discover project Skills by checking .agents/skills/*/SKILL.md and the Skills catalog provided by the current Codex environment. Read relevant instructions before claiming a Skill was used. Do not assume a Skill is installed in every repository or environment. Use brainstorming, writing-plans, TDD, systematic-debugging and requesting-code-review when their task conditions apply. Do not use Impeccable for backend-only work.

## Repository and validation
- Java 25, Spring Boot, Spring Security, Spring Data JPA, MySQL and REST.
- Source packages: src/main/java/com/farol/farol_backend/{controller,service,repository,model,dto,config,security}.
- Tests: src/test/java; run the Maven test suite using the wrapper or installed Maven appropriate to the environment.
- Database changes use manual SQL scripts under src/main/resources/db/manual; application.properties sets Hibernate ddl-auto=none. Inspect schema and script before proposing a migration.
- Keep credentials out of logs and reports. Check the working tree before edits and preserve all existing local changes.