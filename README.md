# Smart Library System

## Team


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

From the repository root, start the app with a fresh directory. Reuse the same path for the restart in step 8.

```sh
demo_dir="$(mktemp -d)"
java -cp target/classes awesometeam.mvc.Main "$demo_dir"
```

Enter each menu option and each input on a separate line. Keep the loan ID printed for the first borrow.

| Step | Menu option and inputs | What to show |
| --- | --- | --- |
| 1 | **3** with `B1`, `Clean Code`, `Book`. Then **3** with `M1`, `Computing Monthly`, `Magazine`. | Add a book and a magazine. |
| 2 | **4** with `U1`, `Alex Reader`, `alex@example.com`, `Regular`. Then **4** with `U2`, `Sam Reader`, `sam@example.com`, `Premium`. Select **1** and **5**. | Show the two items and two members. |
| 3 | **6**, `U1`, `B1`. Save the loan ID and note the due date. Select **10**. | The regular policy gives U1 14 days to return B1. Show the active loan. |
| 4 | **6**, `U2`, `B1`. Then **8**, `U2`, `B1`. | The borrow fails because B1 is already borrowed. The reservation queues U2 for the unavailable book. |
| 5 | **7**, then U1’s saved loan ID. Select **1**, **10**, and **12** with `U2`. | B1 becomes `RESERVED`, the original loan closes, and U2 receives the pickup notification. |
| 6 | **6**, `U2`, `B1`. Select **1**, **10**, and **11**. | U2 borrows the same book for 21 days under the premium policy. Compare the two loan periods. B1 is `BORROWED`, U2’s loan is active, and the reservation is fulfilled. |
| 7 | **12**, `U2`. Then **13**. | Show U2’s reservation, pickup, and borrow notifications. The activity log shows the rejected borrow and the successful operations. |
| 8 | Select **0**. Run the same startup command with the same data directory. Select **1**, **10**, and **12** with `U2`, then **0** to exit. | Replay restores the catalog status, U2’s active premium loan, and the notifications. |

## Design patterns

- **MVC** separates console input and output in `LibraryView`, menu coordination in `LibraryController`, and the library model.
- **Facade** gives the controller and commands one interface for catalog, member, and circulation operations.
- **Command** wraps borrow, return, reserve, and cancel actions for execution through `CommandInvoker`.
- **State** controls item transitions among available, borrowed, and reserved.
- **Strategy** sets loan limits and durations for regular, premium, and teaching assistant members.
- **Observer** delivers circulation events to the activity log and member notifications.

[Editable UML diagram](docs/library-system.drawio)

[UML diagram PDF](docs/library-system.pdf)

[Project report PDF](docs/project-report.pdf)
