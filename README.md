# TAMS - Tax Administration Management System (Java/OOP practical, project folder 27321)

Teaching simulation only: every rate, deadline and amount is fictional and is not official tax law.

## Run
- Linux/macOS: `./run.sh`   (compiles `src` into `bin`, then starts the menu)
- Windows: `run.bat`
- Manual: `javac -d bin $(find src -name "*.java")` then `java -cp bin com.auca.main.Main`
- `./run_demo.sh` replays `DEMO_INPUT.txt` (all acceptance scenarios, with deliberate bad entries) and then gives you the keyboard.
- Needs Java 8 or newer. Menu option 0 exits.

## Structure (root package `com.auca`)
| Package | Content |
|---|---|
| `interfaces` | `Identifiable`, `Validatable` |
| `abstracts` | `TaxParty` (implements both), `RegisteredTaxpayer extends TaxParty` |
| `individualtaxpayer`, `corporatetaxpayer` | extend `RegisteredTaxpayer` |
| `revenueofficer` | extends `TaxParty` |
| `taxtype`, `taxobligation`, `taxdeclaration`, `taxassessment`, `taxpayment`, `penalty`, `taxrefund`, `taxclearance` | implement both interfaces |
| `exceptions` | the 9 mandatory exceptions (`InvalidTaxPeriodException` and `InvalidTaxCalculationException` extend `ValidationException`) |
| `main` | `Main` plus helper classes (not domain types): `Input` (the single shared Scanner), `Validators`, `Store` (fixed-size arrays), `Form` (generic 4-step form engine), `PartyForms`, `TaxForms`, `MoneyForms`, `Reports` |

15 domain types = 2 interfaces + 2 abstract + 11 concrete. Every domain class declares at least 6 own private fields (TaxRefund has 8: `approvedBy`, `approvalDate` were added).
Only typed arrays + counters are used (no List/Map/Set/Stream); money is `BigDecimal`, dates are `LocalDate`.

## How the forms work
Every concrete entity uses the same 4 steps: 1 identification / prerequisite, 2 details, 3 validation / calculations, 4 review / save.
Type `BACK` (previous field, or previous step at the box), `CANCEL` (discard everything), or a field number to edit that field. `*` marks read-only (computed/locked) fields.
Nothing is written to the arrays until SAVE succeeds, so a cancelled form changes nothing (payment/refund cancels print a proof line).
If a referenced record is missing you can "Register prerequisite now" and the original form resumes with your values.

## Design decisions (also useful to explain at the demo)
- Declared tax must equal `taxable x rate / 100` (HALF_UP, 2 dp, tolerance 0.01); otherwise it is rejected. An authorized difference is documented through the assessment's `adjustmentAmount` (total = assessedTax + adjustment, never negative).
- Declaration statuses: FILED / LATE (automatic from the filing date, never edited) / ASSESSED / REJECTED. Assessment: DRAFT / CONFIRMED / CANCELLED. Refund and clearance: PENDING / APPROVED / REJECTED. Transitions are enforced in `Validators.checkTransition`.
- Balance = assessment total + penalties of the obligation - payments (+ refunds already paid back). A negative balance is the verified overpayment a refund can claim; lowering a confirmed assessment (menu 17) is how an overpayment arises.
- Refund approval needs an ACTIVE officer whose approval limit covers the amount. Clearance approval needs: active taxpayer, no overdue unpaid obligation, no unresolved declaration.
- Corporate taxpayers: the inherited first name / last name / date of birth describe the contact person; display name is the legal name.
- IDs and codes are stored in upper case; payments are permanent ledger entries (not updatable); the penalty type is LATE_FILING (base = the late declaration's declared tax, illustrative 5% typed by the user).
- Capacities: 100 individuals, 100 corporates, 50 officers, 30 tax types, 300 each for obligations/declarations/assessments/payments, 200 penalties, 100 refunds, 100 clearances (change the `CAP_*` constants in `Store`).

## Where to change things (live modification)
- Validation rules: `Validators` (and each class's `validate()`); fields/ranges shown in the forms: the spec rows at the top of each form class.
- Menu: `Main.dispatch`; calculations: `TaxType.calculateTax`, `Penalty.calculateAmount`, `Store.balance`, `Store.clearanceBlockers`.
