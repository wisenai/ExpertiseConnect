# ExpertiseConnect

A desktop job-search tool built for an older relative who found mainstream job sites overwhelming.

![Main view](docs/screenshot-main.png)

## The problem

Most job sites are built for fast, mouse-savvy users on big monitors. For a 60-something professional with decades of HR and labor-relations experience, that means tiny fonts, cluttered listings, JavaScript-heavy pages that fail with ad blockers, and search results dominated by roles they would never want. The interesting opportunities, especially short remote contracts where their domain knowledge is genuinely valuable, are buried.

ExpertiseConnect strips that down to the essentials: pick your area of expertise, type a few keywords, and get a short ranked list you can actually read.

## What it does

- Ranks listings by a weighted score that combines expertise match, keyword hits, and domain-relevant terms
- Adjustable font size: 20 / 24 / 28 / 32 px
- One-click high-contrast mode
- "Remote only" toggle (most contract gigs in this space are remote)
- Save interesting jobs with a personal note
- "Open Link" button launches the application URL in the system browser
- Local SQLite database, seeded from a bundled CSV — runs fully offline

## How it works

```mermaid
flowchart LR
    User([User]) --> UI["JavaFX UI<br/>(main.fxml + MainController)"]
    UI -->|reads/writes| Profile[UserProfile]
    UI -->|search/save| Repo[JobRepository]
    Repo -->|JDBC| DB[(SQLite)]
    Repo -->|seedIfEmpty| CSV[/jobs_seed.csv/]
    Repo -->|returns| Job[JobOpportunity]
    Job -->|computeScore profile, query| Profile
    Job --> UI
```

`JobOpportunity.computeScore` is the brain: it gives 4 points for matching the user's expertise area, 2 points per keyword hit in the title or description, 1 point for each domain-bias keyword that appears, a bonus for fully-remote roles, and a small penalty for very long descriptions (older users found those discouraging). Anything below a threshold of 3 is dropped entirely so the results list stays short.

## Tech stack

- Java 21
- JavaFX 21 (FXML + CSS)
- SQLite via `sqlite-jdbc`
- Maven (with `javafx-maven-plugin` so no manual JavaFX SDK setup)

## Run it

```bash
mvn javafx:run
```

That's it. On first launch the app creates `data/expertiseconnect.db` and seeds it from the bundled CSV. To start over with a fresh database, delete that file and run again.

To build a runnable jar:

```bash
mvn clean package
```

## Design decisions

- **Weighted scoring instead of plain keyword search.** A user's expertise matters more than a keyword they happened to type, so the score weights reflect that.
- **Hard threshold to keep the list short.** Returning every match scrolled forever; capping at score >= 3 forces the algorithm to be confident before showing a result.
- **CSV seed, not a hard-coded list.** Jobs change. The CSV is a swap-in file and the app rebuilds the DB on demand.
- **Runtime style injection for accessibility.** Font size and contrast are set on the scene root so every control updates instantly without re-rendering the FXML.
- **Verbose `if`-blocks over clever one-liners.** This was deliberate — easier to read, easier to extend, and the runtime cost is irrelevant for an interactive desktop UI.

## Roadmap

- Pluggable connectors for live job-board APIs instead of a static CSV
- Fuzzy matching so typos don't kill a search
- Screen-reader pass with a real assistive-tech audit
- `jpackage` / `jlink` installers so the user never sees a terminal

## Acknowledgements

Built for a family member who patiently sat through every iteration. Their feedback shaped almost every UI decision in here.

## License

MIT — see [LICENSE](LICENSE).
