# Smart Library System

## Team

**Team ID** ____________________

| Slot | Name | Student ID |
| --- | --- | --- |
| 1 | Ibrahim Mahrous | 2300173 |
| 2 | Mohamed Emad | 2300615 |
| 3 | Abdelrahman Yasser | 2300397 |
| 4 | Abderahman Megahed  | 2600390 |
| 5 | Ahmed Emad  | 2201400 |

## Assigned scenario

Build a console-based library system for managing a catalog, registering members, lending and returning items, and handling reservations. The system also shows member notifications and an activity log. Circulation events are saved and replayed when the application restarts.

## Java version and run instructions

Use **JDK 27** and Maven. From the repository root, run:

```sh
java -version
mvn clean package
java -cp target/classes awesometeam.mvc.Main
```

The console uses `data/` under the working directory by default. To use a separate data directory, pass its path as the first argument:

```sh
java -cp target/classes awesometeam.mvc.Main path/to/data
```

The data directory contains `items.csv`, `members.csv`, and `events.csv`. A new directory starts with an empty library. Use Maven's `mvn test` to run the tests without packaging the application.

## Demo sequence

From the repository root, start the app with a fresh directory. Reuse the same path for the restart in step 13.

```sh
demo_dir="$(mktemp -d)"
java -cp target/classes awesometeam.mvc.Main "$demo_dir"
```

Enter each value on a separate line, in the order listed. The system generates loan and reservation IDs. Use the IDs shown in your run wherever a step references them.

| Step | Menu option and inputs | What to show |
| --- | --- | --- |
| 1 | **3** four times with `B1`, `Clean Code`, `Book`<br>`B2`, `Design Patterns`, `Book`<br>`B3`, `Algorithms`, `Book`<br>`M1`, `Computing Monthly`, `Magazine` | Each item starts as `AVAILABLE`. The controller reads input through the view and uses the facade to add items. |
| 2 | **4** with `U1`, `Alex Reader`, `alex@example.com`, `Regular`. Then **4** with `U2`, `Sam Reader`, `sam@example.com`, `Premium`. | The members have different borrowing strategies. |
| 3 | **2**, `magazine` | The catalog search finds `M1` by item type. |
| 4 | **6** with `U1` and `B1`, then repeat for `B2` and `B3`. Save the loan ID printed for `B1`. | The command invoker runs the borrow commands. Regular loans are due 14 days after borrowing. |
| 5 | **6**, `U1`, `M1` | The regular member is refused because they already have three active loans. |
| 6 | **6**, `U2`, `M1` | The premium member borrows the magazine with a 21-day loan period. |
| 7 | **8**, `U2`, `B1`. Save the reservation ID. | The reservation command adds `U2` to the queue for the borrowed book. |
| 8 | **7**, then the `B1` loan ID from step 4. Select **1**. | Returning the book changes its status from `BORROWED` to `RESERVED` for the waiting member. |
| 9 | **12**, `U2` | The notification observer shows that `B1` is ready for pickup. |
| 10 | **9**, then the reservation ID from step 7. Select **1**. | Cancelling the reservation releases the hold and makes `B1` `AVAILABLE`. |
| 11 | **13** | The activity log shows successful operations and the rejected borrow attempt from step 5. The rejection goes to the activity log only. |
| 12 | **0** | Exit the application. |
| 13 | Run `java -cp target/classes awesometeam.mvc.Main "$demo_dir"` again. Select **1**, **10**, **11**, **12** with `U2`, then **13**. | Event replay restores the three active loans, the available `B1`, the empty reservation list, and the previous notifications and log entries. Select **0** to exit. |

## Design patterns

- **MVC** separates console input and output in `LibraryView`, menu coordination in `LibraryController`, and the library model.
- **Facade** gives the controller and commands one interface for catalog, member, and circulation operations.
- **Command** wraps borrow, return, reserve, and cancel actions for execution through `CommandInvoker`.
- **State** controls item transitions among available, borrowed, and reserved.
- **Strategy** sets loan limits and durations for regular, premium, and teaching assistant members.
- **Observer** delivers circulation events to the activity log and member notifications.
- **Event sourcing** rebuilds circulation state by replaying the CSV event history after loading the catalog and member snapshots.

[Editable UML diagram](docs/library-system.drawio)
