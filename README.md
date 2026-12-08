# TruckTrack

TruckTrack is our CSC207 app for food truck owners. We're building it to manage
menus, take customer orders, track cooking tickets, and review sales in one place.

Team: Talha Efe Ustun, Yiwei (Levi) Pan, Sophie Shu, and Heng Zhu.

## Team overview

| Lead | Area | Planned features |
| --- | --- | --- |
| Talha | Accounts and audio | Login, sign-up, log out, and editing the owner's profile and truck details; spoken ready-order announcements. |
| Levi | Menu management and sales summary | Adding, editing, and archiving menu items, changing availability, categories and prep times, and viewing a sales summary. |
| Heng | Recommendations and analytics | Ranking menu items by sales, weekly earnings reports, and suggesting which open order to cook next. |
| Sophie | Ordering and order lifecycle | Taking, editing, cancelling, and completing orders; moving orders through cooking to ready; the app's visual design. |

These features connect through shared menu and order data. Menu management and
the sales-summary screen are runnable. The shared entities, including `Order`
with its lifecycle, are in place. Sign up, login and log out work. Orders can be
taken, cooked, edited, cancelled and handed over, and the Cooking screen suggests
which order to cook next.

## Current implementation

- Add menu items with name, description, positive price, and an optional local image.
- Edit details while keeping a stable item ID.
- Mark items available or sold out.
- Archive items while retaining their records; show archived items with a filter.
- View a date-range sales summary: revenue, completed orders, units sold, and item totals.
- Save/reload menu data with JSON persistence; keep purchase prices independent of menu edits.
- Run the Swing screens independently of the team's upcoming login/order integration.
- Define `Owner` (password stored as a hash) and `Truck` entities for accounts and truck profiles.
- Define `Order`, whose lifecycle uses the State pattern, with tests for every valid and invalid transition.
- Rank menu items by units sold, revenue, least sold or trending over a chosen period, in the Analysis tab.
- Show weekly earnings: revenue per day, the week's total and the change from the week before.
- Label each open order on the Cooking screen with its place in the cooking queue, e.g. "Cook 1st · Already cooking".

## Run

Requires JDK 11 or newer and Maven.

```sh
mvn verify
mvn exec:java
```

`mvn verify` runs the tests and Checkstyle and writes the JaCoCo coverage report to
`target/site/jacoco/index.html`. The app starts on the login screen: click
"Create an account", then log in to open your truck. Accounts are saved in
`data/accounts.json`, and only a hash of each password is stored.

While developing you can skip login and open a truck directly:

```sh
mvn exec:java -Dexec.args="--data-dir demo-data --truck-id truck-1"
```

`--truck-id` is a development shortcut, not authentication.
A missing completed-sales file produces an empty report. No sales are invented.
For the documented sample fixture and integration instructions, see
[Levi's module guide](docs/levi-menu-module.md).

## Cloud storage (Supabase)

Everything (accounts, menu, orders and sales) can be stored in Supabase, through
its REST API and Supabase Auth. The app uses Java's built-in HTTP client, so there
is no extra dependency.

1. In the dashboard, open Authentication > Sign In / Providers > Email and turn
   off **Confirm email**. Owners sign up with a username, which the app turns into
   a stand-in email (`username@trucktrack.app`), so no confirmation could arrive.
2. In the Supabase SQL editor, run [`supabase/schema.sql`](supabase/schema.sql).
   It's safe to re-run, and it upgrades a project made from an older copy.
3. Copy `.env.example` to `.env` (git-ignored) and fill in `SUPABASE_URL` and
   `SUPABASE_ANON_KEY` from Project Settings > API. Environment variables with
   the same names also work.
4. Run `mvn compile exec:java`. When credentials are found the app uses Supabase,
   and it prints which storage it chose. Use `--storage json` or
   `--storage supabase` to pick one explicitly. Development mode (`--truck-id`)
   skips login, so it always uses local JSON.

Security: passwords live only in Supabase Auth; no table stores a password or a
hash. Row-level security lets a logged-in owner see and change only their own
truck's rows, and the anon key that ships in the app can't read any table. For
browsing, the `order_overview` and `sales_overview` views show each order and sale
with its truck, owner, order number and total. Images still stay local. Tests
never touch the network: the Supabase classes are tested with a fake HTTP transport.

## Levi's user story and use cases

As a truck owner, I want to manage my menu and item availability and inspect my
sales summary, so that the menu reflects what I can sell and I can review sales.

| Use case | Trigger and successful result | Alternatives |
| --- | --- | --- |
| Add menu item | Owner enters details and presses Add; item is saved and listed. | Missing name, invalid/nonpositive price, or storage failure shows an error and preserves input. |
| Edit menu item | Owner selects an active item and saves revised details; the same ID is retained. | Missing/foreign/archived item or invalid details fail without changing the saved record. |
| Archive menu item | Owner selects and confirms archive; item is hidden from the active menu and kept in history. | Cancelling the dialog does nothing; an already archived item remains archived. |
| Change availability | Owner toggles an active item between available and sold out. | Archived/missing/foreign items cannot be changed. |
| View sales summary | Owner chooses an inclusive date range; completed-sale totals are displayed. | Empty data shows zeros; invalid dates or unreadable data show errors. |

Precondition: the enclosing application supplies the owner's selected truck ID.
The standalone launcher supplies it for development; authentication is a separate
team integration. For add/edit/availability/archive, the postcondition is visible
success only after persistence succeeds.

## Talha's part: accounts and truck profiles

User story: As a food truck owner, I want to sign up and log in so that I only see
my own truck's menu, orders and sales. I also want to update my profile and my
truck's details.

Use cases:

| Use case | What happens | When it fails |
| --- | --- | --- |
| Sign up | Owner enters a username, password, name and truck name. A new account and truck are saved. | Username already taken, password too short, or missing fields. |
| Log in | Owner enters username and password. The app opens with their truck. | Wrong username or password. |
| Log out | Owner logs out from Settings and goes back to the login screen. | - |
| Edit profile | Owner changes their name or email. | Invalid email or empty name. |
| Edit truck | Owner changes the truck name or cuisine. | Empty truck name. |

Progress so far: all five use cases work and have tests. Passwords are hashed with
PBKDF2 and accounts are saved in `data/accounts.json`. `SpeechOrderAnnouncer` says
"Order twelve is ready for pickup" and is ready for the mark ready step.

## Sophie's part: ordering and the order lifecycle

User story: As a truck owner, I want to take an order from the current menu,
change it while it's being made, and move it through to pickup, so that what we
cook matches what the customer asked for and they know when it's ready.

Use cases:

| Use case | What happens | When it fails |
| --- | --- | --- |
| Place order | Owner taps items on the New order tab. A new order is saved as placed, with the next order number. | Empty order, or an item that is sold out, archived or missing. Items are checked again when the order is placed. |
| Edit order | Owner presses Edit on a ticket, changes the cart, and saves. | The order is already ready or finished, it would be left with no items, or an added item is sold out. |
| Cancel order | Owner presses Cancel on a ticket and confirms. The order never counts as a sale. | The order is already ready or finished. |
| Start cooking | The ticket moves from New to In progress. | The order isn't placed. |
| Mark ready | The ticket moves to Ready and its number is announced out loud. | The order isn't in progress. A failed announcement never stops the order being ready. |
| Finish order | Owner presses Hand over. The order is completed and saved as a sale, so it shows in the sales summary. | The order isn't ready. |

Progress so far: all six use cases work and have tests, as do loading the open
orders and the menu for the order screen. Orders are saved with everything else
(Supabase, or `data/orders.json` without it), so open tickets come back after a
restart. Order numbers count up per truck and start again at 1 each day.

## Heng's part: recommendations and analytics

User story: As a truck owner, I want to see which menu items sell best, how much I
earn each week and which open order to cook next, so that I can plan my stock, tell
whether business is growing and keep waits short during a rush.

Use cases (lead: Heng):

| Use case | Status | What happens | **Alternatives** |
| --- | --- | --- | --- |
| Rank items | **MVP, done** | Owner opens the Analysis tab and picks a period (last day, 7 days, 30 days or year) and a sort. Menu items are listed with their rank, units sold and revenue. | 1. No sales in the period empties the table and shows "No sales in this period."<br>2. Trending with no sales in the period before empties the table and shows "There is no previous data to compare to."<br>3. Sales that can't be loaded show an error and keep the last ranking on screen. |
| Weekly earnings | **Done** | Owner opens Analysis → Weekly earnings and picks this week, last week, 2 or 3 weeks ago. Revenue for each day (Monday to Sunday), the week's total and the change from the week before (in dollars and percent) are shown. | 1. Days without sales show $0.00.<br>2. No sales in the week before shows "No prior data".<br>3. 3. Sales that can't be loaded show an error and keep the last report on screen.|
| Order priority | **Done** | Owner opens the Cooking tab. Every order that still needs cooking shows its place in the queue on its ticket, e.g. "Cook 1st · Already cooking" or "Cook 2nd · Waiting to start", and the labels update whenever an order is placed, started, marked ready, finished or cancelled. | 1. Ready orders get no label.<br>2. No open orders means no labels.<br>3. Orders that can't be loaded show an error on the board and keep the tickets as they are. |

Hourly salse insight partly overlap with Levi's View sales summary (both total completed sales over time), so we put the time into Order priority instead.

Rank items can sort four ways:

- **Units sold:** most units first.
- **Revenue:** most money earned first.
- **Least sold:** fewest units first, to spot items worth dropping or promoting.
- **Trending:** biggest rise in units compared with the period of the same length
  just before, so new favourites rise to the top and fading items sink.

**Rank items rules**

If two items tie, a second number decides (for example, more revenue wins when
units are equal). If they still tie, the item ID decides, so the list is always
in the same order.

Units sold, Revenue and Least sold list only the items sold in the chosen period.
Only Trending looks at the period before: an item that sold then but not now
appears with 0 units, so it can be seen dropping.

Each sort is its own class behind one interface (the Strategy pattern), so a new
ranking can be added without changing the use case. Every sort extends
`TieBreakingSort` (the Template Method pattern): its final `compare` always checks
the main number, then the second number, then the item ID, and each sort only
supplies its two numbers, so no sort can skip the tie-break.

**Weekly earnings rules**

Weeks run Monday to Sunday. Like Rank items, Weekly earnings uses the computer's
time zone, so a sale late on Sunday evening counts for Sunday, not Monday.

**Order priority rules**

Orders already cooking come first, so the cook finishes what was started; then
orders waiting to start, longest-waiting first; if two were placed at the same
moment, the lower order number goes first. Ready orders are done cooking, so they
get no place. It only suggests: tickets are not moved and no order is changed or
saved. The order storage already shared by the ordering use cases
(`OrderDataAccess`) also implements its data access interface, so it needs no
extra data access class.

**Data each use case reads**

Rank items and Weekly earnings read the logged-in truck's completed sales only,
so cancelled or unfinished orders never count. Order priority reads the truck's
open orders instead.

## Clean Architecture

```text
src/main/java/
  entity/               MenuItem, Owner, Truck, and immutable completed-sale snapshots
  use_case/             One action per package, with boundary and data-access interfaces
  interface_adapter/    Controllers, presenters, screen state, ViewModels and listeners
  data_access/          JSON and Supabase persistence implementations
  view/                 Swing panels
  app/                  Main and AppBuilder; each area will wire its screens in its own module
src/test/java/           Domain, use-case, persistence, adapter, view, and integration tests
```

The Entity and Use Case layers do not import Swing, concrete presenters, JSON, or
concrete data-access implementations. The project uses the custom listener style
from the current course `ca-login` example. Full interface and data contracts are
in [the module guide](docs/levi-menu-module.md).

Domain objects currently implemented:

- `MenuItem`: ID, truck ID, name, description, integer price in cents, image reference,
  availability, archived status, category, and prep time; immutable
  detail/availability/archive operations.
- `CompletedSale`: sale/truck IDs, completion timestamp, and immutable sale lines.
- `SaleLine`: item ID, purchase-time name and unit price, quantity, and exact line total.
- `Owner`: ID, username, password hash, display name, email, and truck ID.
- `Truck`: ID, owner ID, name, and cuisine.
- `Order` and `OrderItem`: an order's lines (name and price copied at order time),
  number, timestamps, and status. Status changes follow the State pattern:
  `PLACED → IN_PROGRESS → READY → COMPLETED`, or `CANCELLED` from the first two.
  A completed order becomes a `CompletedSale`.

`CompletedSale` is the read-only reporting input for the sales summary and
analytics. Finishing an order saves one to `completed-sales.json`, which the sales
summary already reads.

## Remaining team integrations

- Save orders and completed sales from Sophie's order workflow.
- Use `CompletedSale` totals in both the sales summary and Heng's analytics, so
  they always agree.
- Supabase cloud storage covers accounts (through Supabase Auth), the menu, orders
  and completed sales, with row-level security per truck.
- Additional design pattern: the State pattern on the order lifecycle (in
  `entity/Order`). `MenuState` is unrelated screen data.

Reference structure: [official course ca-login](https://github.com/CSC207-2026F-UofT/ca-login)
and [Chapter 11](https://github.com/CSC207-UofT/207-course-notes/blob/main/11-clean-architecture.md).
