# FEATURE — m12-database-design

| Field | Value |
|---|---|
| Feature name | `m12-database-design` |
| Created | 15/12/2026 |
| Last updated | 15/12/2026 |
| Owner(s) | Minh |
| Related plan | [plan.md](./plan.md) |

## 1. DESCRIPTION

The [Vietnamese report section](../../database/reports/m12-database-design.md) explains the 15 tables in the PostgreSQL schema. A single overview connects the primary keys to 33 foreign keys. Examples show how private history and group access depend on the model.

## 2. PURPOSE / USE CASE

- **Actor** — The team preparing the V2 report and the reader assessing its database design.
- **Trigger** — Assemble the database section in C10 or review relationships after a schema change.
- **Goal** — Trace data ownership, uniqueness and membership boundaries without reproducing the full schema reference.

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| CREATED | `docs/ai/m12-database-design/plan.md` | Approved scope and completed checks |
| CREATED | `docs/database/reports/m12-database-design.md` | Vietnamese section with a relative figure reference, 15 table descriptions and five constraint topics |
| CREATED | `docs/database/reports/m12-erd.mmd` | Mermaid ER model with key fields, role labels and exact column mappings in comments |
| CREATED | `docs/database/reports/m12-erd.png` | Print layout of the model, 3000 × 4100 pixels |
| CREATED | `docs/ai/m12-database-design/m12-database-design.md` | Handoff, verification and limits |
| MODIFIED | `docs/ai/work-log.md` | M12 progress and decisions |

## 4. DATA AND PROTOCOL

### Database changes

None. The model was checked against [schema.sql](../../../script/schema.sql) at `1c15b03` and the [design baseline](../../database/design-baseline.md). The schema includes two deferred-in-creation-order cursor references added with ALTER TABLE. Both are enforced immediately.

### Socket messages

None. The report describes existing behavior without changing the wire protocol.

On 18/12 the report adopted the printed cursor labels “Đã đọc” and “Đã xóa đến”. The example now uses admin removal and re-addition, reflecting the available group commands. The printed ERD and its Mermaid source are unchanged.

## 5. HOW TO RUN / TEST

### Prerequisites

A Markdown viewer and the adjacent PNG suffice for reading. The verification environment used PowerShell, Python, Pillow, Node.js, Mermaid 11.17.2, Marked, Puppeteer Core and local Chrome. Rendering tools were installed in a temporary directory outside the repository.

### How to run

Open the [report](../../database/reports/m12-database-design.md) and insert the [PNG](../../database/reports/m12-erd.png) at its original aspect ratio. The print check used a 151 mm wide image, 11 pt body text and 10 pt table text. Keep the caption with the figure. Apply the final numbering during C10.

The following commands were used from the repository root. The Node commands refer to the temporary verification drivers used during this session.

```powershell
node "$tmp/render.cjs"
node "$tmp/preview.cjs"
git -c core.safecrlf=false diff --check
git status -sb -uall
```

### How to test

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | Compare SQL table declarations with the Mermaid entities and Markdown rows using Python. | The same 15 names and ordered primary keys occur once in each representation. | PASS |
| 2 | Match SQL child and parent columns by foreign key ID, including ALTER TABLE. Check optionality against column nullability. | All 33 relationships match, including F23, F24 and F25. | PASS |
| 3 | Review SQL CHECK expressions, unique predicates and baseline section 10 against the examples. | The text separates SQL integrity from access checks and cryptography. | PASS |
| 4 | Render the Mermaid source, inspect the print layout and preview the section on A4. | The model renders with 15 entities and 33 relations. The PNG is legible with a caption, key fields and a relationship legend. | PASS |
| 5 | Resolve the Markdown image link and verify the PNG with Pillow. Inspect the three preview pages. | The section fits the test layout with one page each for the overview, inventory and constraints. | PASS |
| 6 | Check whitespace and compare tracked and untracked paths with the approved list. | Only the six listed documentation files change. | PASS |

## 6. TECHNICAL NOTES

- The [Mermaid source](../../database/reports/m12-erd.mmd) lists one edge per constraint, including composite keys. An optional reference in the overview can still be mandatory for one message type. For example, F23 is required for GROUP messages.
- The PNG uses a custom print layout derived from the Mermaid entities and relationships. Arrows point from child to parent. Solid and dashed arrows distinguish mandatory and nullable references in this image. Standard Mermaid ER notation uses endpoint symbols for cardinality.
- No networking changes. The application retains its existing Java socket transport.

### Changes from the original plan

None. One overview remained readable at A4 size after adjusting edge routes and labels.

## 7. KNOWN ISSUES / LIMITATIONS

- A standard Mermaid renderer will arrange the same model differently. After editing relationships, update the print layout and verify the PNG again.
- Final report styles may shift pagination. The shared V2 PDF and its figure numbering belong to C10.
