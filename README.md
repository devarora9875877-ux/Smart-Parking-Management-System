# Smart Parking Management System

## Run in VS Code

Open the folder containing `src`, `database` and this README. Install a JDK (for example, JDK 21) and start MySQL Server. Run the commands below from the project root in the VS Code PowerShell terminal.

### Set up MySQL

Run `mysql -u YOUR_USERNAME -p` with a MySQL account that can create databases and tables. Enter the password at the prompt. In the MySQL client, run

```sql
SOURCE database/smart_parking.sql
SHOW TABLES;
exit
```

The script creates and selects the `smart_parking` database and creates the `vehicles`, `customers`, `parking_tickets`, `payments`, and `parking_history` tables. Alternatively, open the script in MySQL Workbench and execute the entire file.

### Configure the driver and login

1. Check for a MySQL Connector/J JAR in `lib/`. If missing, [download Connector/J](https://dev.mysql.com/downloads/connector/j/), choose the platform-independent archive, extract it and copy the `mysql-connector-j-*.jar` file into `lib/`. In VS Code, check **Java Projects > Referenced Libraries** for the JAR.
2. Make a copy of `db.properties.example` named `db.properties` beside the README. Enter your local MySQL username and password in that copy. Change the URL only if you use a different server, port or database. In a properties file, write each literal backslash as two backslashes.
3. Run Java from the project folder. Both `ConnectionTest` and the application use `DatabaseConnection.getConnection()`. Git ignores `db.properties`. Keep that file private and out of any ZIP you share.

### Compile and launch

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac -cp "lib/*" -d out src/*.java
java -cp "out;lib/*" ConnectionTest
```

After the connection succeeds, start the console application.

```powershell
java -cp "out;lib/*" Main
```

Choose **7** in Admin to enter Parking. Parking **9** returns to Admin and keeps all active tickets. Admin **8** closes the program.

### Check all three modules on macOS or Linux

Run these commands from the project folder with JDK 21. The first three programs work without a database.

```sh
javac --release 21 -cp "lib/*" -d out src/*.java tests/*.java
java -cp "out:lib/*" Member2Tests
java -cp "out:lib/*" ParkingSimulation
java -cp "out:lib/*" Member3Tests
```

After setting up the database and login above, run the connection check and the full menu.

```sh
java -cp "out:lib/*" ConnectionTest
java -cp "out:lib/*" Main
```

### Local integration results

The combined code compiled and passed the parking and billing tests on JDK 21 and 27. The console workflow ran on JDK 27 with an isolated MariaDB 11.4.5 server, the project SQL and MySQL Connector/J. JDK 21 also read the saved history. The team's own MySQL login still needs verification.

| Check | Observed result |
| --- | --- |
| Parking and billing | Two gates competed for the last car space. One succeeded. A visit of one hour and one second used two billable hours. The ticket kept the exact time used for billing. |
| Gate simulation | On each JDK, 100 offline runs and a run using the shared registry produced three distinct tickets and spaces for four requests. A separate stress test repeated the race for the last car space 250 times with ten gates. Only one gate succeeded each time. |
| Registration and payment | Registered two cars, one bike and a customer. A duplicate registration was rejected. An invalid payment kept the car parked. UPI, cash and card payments completed three visits and released all 12 spaces. |
| Failed history write | Forcing the final insert to fail left the vehicle parked. The transaction left zero new ticket, payment or history rows. |
| Restart | Three completed visits and Rs. 250 remained visible after restarting the application. Another visit reused the display ID T1 with a new database ID and raised the total to Rs. 350. |

Active tickets and occupied spaces are held in memory. Complete the visit before closing the application to save it. Admin blocks removal while a vehicle is parked. MySQL protects vehicles linked to customers or completed visits. The registry explains which link blocked deletion when MySQL reports the constraint name.

## Member 2 · Concurrent parking gates

Run the demo from the project root with a JDK. The default run uses two sample cars and one bike in a fresh one-floor lot. It works offline.

```sh
javac -d out src/*.java
java -cp out ParkingSimulation
```

To use **three distinct existing registrations**, complete the MySQL setup above and substitute three real plates in the command for your operating system.

```sh
# macOS or Linux
java -cp "out:lib/*" ParkingSimulation PB01AB1234 PB02AB1234 PB03AB1234

# Windows PowerShell
java -cp "out;lib/*" ParkingSimulation PB01AB1234 PB02AB1234 PB03AB1234
```

The simulation looks up the three vehicles through `VehicleRegistry.searchVehicle()` before starting the threads. This uses Member 1's `VehicleRepository` and `DatabaseConnection`. Missing or repeated registrations stop the demo. A failed lookup due to a database error also stops it. The demo only reads registration data. Active tickets, slot occupancy and the ticket counter live in memory for one run while the team decides on MySQL persistence.

### What the demo checks

Four `ParkingGate` tasks wait together at a `CyclicBarrier`. The executor provides four threads so every task can reach that barrier. Gates 1 and 2 request the first vehicle. Gates 3 and 4 request the other two vehicles.

All gates use **one ParkingManager for the lot**. Its synchronized `parkVehicle` method holds the same lock from the duplicate check through slot selection, parking, ticket creation and counter update. The next gate therefore sees the previous booking. Exit and active ticket lookups use the same lock. This protects gates sharing that manager in one Java process.

One possible run looks like this. Gate order in the printout follows submission order. Either of the first two gates can win, and ticket numbers depend on which thread entered the manager first.

```text
Gate 1 | PB01AB1234 | T1 | F1-01
Gate 2 | PB01AB1234 | rejected
Gate 3 | PB02AB1234 | T3 | F1-02
Gate 4 | PB03AB1234 | T2 | F1-04
PASS: 4 requests, 3 unique tickets, 3 occupied slots, 1 duplicate rejected.
```

Each `Future.get()` returns that gate's result. The simulation checks unique ticket and slot IDs, the vehicle in each slot, the manager's active ticket for each successful plate and the occupied count. A mismatch throws an exception. Repeating the demo should always give the same PASS totals.

### Parking checklist

Use a fresh two-floor lot with one manager for the following checks. With the console, register vehicles first, then enter the parking menu. Constructor checks can be run directly from a Java scratch file.

| Case | Action | Expected result |
| --- | --- | --- |
| Normal entry | Park one car and one bike. | T1 uses F1-01 and T2 uses F1-04. Ten spaces remain. |
| Bad inputs | Construct floor 0 or -1, a blank slot ID, or a slot of type Truck. Try adding floor 1 twice. | Invalid constructors throw `IllegalArgumentException`. Adding a duplicate floor returns false. |
| Invalid vehicle | Pass null or an unsupported vehicle type to the manager. Try a bike in a car slot or a second car in an occupied slot. | The manager returns null or the slot returns false. Occupancy stays unchanged. |
| Duplicate | Submit the same plate twice, varying case or surrounding spaces. | Only one ticket is active for that plate. |
| Capacity | Park six cars, then attempt a seventh. Fill all six bike spaces and try another bike. | Car four gets F2-01. Car seven fails even with bike spaces free. At 12 occupied, another bike fails too. |
| Exit and reuse | Exit a parked car, exit it again, then park another car with only that space free. | The first exit records the time. The second returns null. The new ticket uses the freed space and the old ticket still identifies the original car. |
| Simultaneous gates | Run `ParkingSimulation` several times. | Exactly one of gates 1 and 2 is rejected. Each successful ticket has a unique space and the run prints PASS. |

---

> The Member 2 notes and sample output below describe the original parking-module evaluation. The current vehicle registry stores vehicles and customers in MySQL. Member 3's current billing, payment, and history behavior is documented in the section near the end of this README.

## Member 2 · Parking Management · Evaluation 1

The console application starts with two floors. Each floor has three car slots and three bike slots. You can register a vehicle, park it, look up its active ticket, record its exit, and see the current occupancy.

The `ParkingManager` keeps currently active parking tickets in memory. Member 3 saves completed tickets, payments, and history to MySQL after a successful payment simulation. Vehicle and customer records are also stored in MySQL.

## How the classes work

### 1. `ParkingSlot`

One `ParkingSlot` object represents one space in the lot.

| Variable | Meaning |
| --- | --- |
| `slotId` | Slot label, such as `F1-01`. |
| `slotType` | The kind of vehicle the slot accepts, `Car` or `Bike`. |
| `parkedVehicle` | The `Vehicle` object in the slot. `null` means the slot is empty. |

| Method | What it does |
| --- | --- |
| `ParkingSlot(slotId, slotType)` | Sets the slot ID and type and starts the slot empty. |
| `getSlotId()`, `getSlotType()`, `getParkedVehicle()` | Read the private fields. |
| `isAvailable()` | Returns `true` when `parkedVehicle` is `null`. |
| `parkVehicle(vehicle)` | Returns `false` for a missing vehicle, an occupied slot, or a type mismatch. Otherwise it stores the vehicle and returns `true`. |
| `removeVehicle()` | Sets `parkedVehicle` back to `null`, freeing the space. |
| `displaySlotDetails()` | Prints the slot ID, type, and availability. Occupied slots also show the vehicle’s registration number. |

### 2. `ParkingFloor`

One `ParkingFloor` object contains all six spaces on one level.

| Variable | Meaning |
| --- | --- |
| `floorNumber` | The floor number used in the display and in slot IDs. |
| `slots` | A `ParkingSlot[2][3]` array. Row `0` holds cars and row `1` holds bikes. |
| `row`, `column` | Array indexes used by the nested `for` loops. |
| `slotNumber` | Counts from 1 through 6 while the constructor creates slots. |
| `availableCount`, `totalCount` | Counters used to calculate availability and occupancy. |

| Method | What it does |
| --- | --- |
| `ParkingFloor(floorNumber)` | Creates the 2D array and fills each cell with one slot. Floor 1 gets IDs `F1-01` through `F1-06`. |
| `getFloorNumber()`, `getSlots()` | Read the floor number and provide access to its slots. |
| `findAvailableSlot(vehicleType)` | Walks the array row by row and returns the first empty matching slot, or `null`. |
| `getAvailableSlotCount()` | Counts slots for which `isAvailable()` is `true`. |
| `getOccupiedSlotCount()` | Subtracts available slots from the total number of cells. |
| `displayFloorDetails()` | Prints the floor number and calls `displaySlotDetails()` for each slot. |

### 3. `ParkingLot`

The `ParkingLot` object groups all floors and calculates totals for the whole lot.

| Variable | Meaning |
| --- | --- |
| `parkingLotName` | The name printed at the top of the status display. |
| `floors` | An `ArrayList<ParkingFloor>` that stores floors in the order they were added. |
| `availableCount`, `occupiedCount` | Running totals as the code visits each floor. |

| Method | What it does |
| --- | --- |
| `ParkingLot(parkingLotName)` | Sets the lot name and creates an empty floor list. |
| `addFloor(floor)` | Checks the floor number against the existing list and adds the floor only if its number is new. A successful add returns `true`. |
| `getFloors()` | Returns a copy of the list, so adding to that copy leaves the lot’s list alone. |
| `findAvailableSlot(vehicleType)` | Asks each floor for a suitable slot in order and returns the first result. If every floor returns `null`, the lot returns `null` too. |
| `getTotalSlots()` | Adds available and occupied slots. |
| `getAvailableSlots()`, `getOccupiedSlots()` | Sum the corresponding counts from each floor. |
| `displayParkingStatus()` | Prints every floor’s slots followed by the three capacity totals. |

### 4. `ParkingTicket`

A `ParkingTicket` represents one visit to the lot. Parking the same vehicle again after exit creates a new ticket.

| Variable | Meaning |
| --- | --- |
| `ticketId` | The visit number, such as `T1`. |
| `vehicle` | The vehicle this ticket belongs to. |
| `parkingSlot` | The slot assigned to this visit. |
| `entryTime`, `exitTime` | `LocalDateTime` values for when the vehicle arrived and left. `exitTime` starts as `null`. |
| `endTime` | The recorded exit time for a completed visit, or the current time for an active visit. |

| Method | What it does |
| --- | --- |
| `ParkingTicket(ticketId, vehicle, parkingSlot, entryTime)` | Stores the session details and leaves the exit time unset. |
| `getTicketId()`, `getVehicle()`, `getParkingSlot()`, `getEntryTime()`, `getExitTime()` | Read the ticket details. |
| `setExitTime(exitTime)` | Records the exit timestamp when the manager processes the exit. |
| `getParkingDurationMinutes()` | Uses `Duration.between(entryTime, endTime).toMinutes()` to return whole elapsed minutes as a `long`. A 30-second stay displays as `0` minutes. |
| `displayTicketDetails()` | Prints details from the ticket’s own `vehicle` field, plus the slot ID and times. This keeps the vehicle details correct after the slot is reassigned. |

### 5. `ParkingManager`

The manager connects the parking layout with the list of tickets for vehicles currently parked.

| Variable | Meaning |
| --- | --- |
| `parkingLot` | The lot the manager uses to find and display slots. |
| `activeTickets` | An `ArrayList<ParkingTicket>` containing current visits only. |
| `ticketCounter` | Starts at 1 and increases after each successful entry. |
| `ticketIndex` | The position of a matched ticket in `activeTickets`. `-1` means the search found no match. |
| `searchNumber` | The registration number after removing leading and trailing spaces. |

| Method | What it does |
| --- | --- |
| `ParkingManager(parkingLot)` | Stores the lot, starts the empty ticket list, and initializes the counter. |
| `parkVehicle(vehicle)` | Validates the details, rejects duplicate parking, finds a compatible slot, records entry time, and adds and returns the new ticket. A failed entry returns `null`. |
| `exitVehicle(registrationNumber)` | Finds the ticket, records exit time, frees the slot, removes the ticket from the active list, and returns the completed ticket. Returns `null` if the vehicle is absent. |
| `searchParkedVehicle(registrationNumber)` | Returns the active ticket matching the registration number, or `null`. |
| `findTicketIndex(registrationNumber)` | Shares the same indexed `for` loop between search and exit. It compares numbers with `equalsIgnoreCase()`. |
| `isBlank(text)` | Checks whether a value is `null`, empty, or made up of spaces. |
| `displayActiveTickets()`, `displayParkingStatus()` | Print the current tickets and pass the request to the lot for the status display, respectively. |

### 6. `Main`

`Main` starts the console application and turns menu choices into calls to the other classes.

| Variable | Meaning |
| --- | --- |
| `parkingLot`, `manager` | The single lot and the manager that handles parking and tickets. |
| `registry` | `VehicleRegistry` used to register and look up vehicle records in MySQL. A registered vehicle stays registered after it exits. |
| `scanner` | The single `Scanner` for all console input. |
| `choice`, `parkingChoice` | The selected option in the admin menu and parking menu. Option 7 enters the parking menu; option 9 returns from it. |
| `type`, `registrationNumber`, `brand`, `vehicleName` | Registration input. Brand is the maker, such as Toyota. Vehicle name is the model, such as Fortuner. |

| Method | What it does |
| --- | --- |
| `main(args)` | Creates the lot, adds floors 1 and 2, creates the manager and scanner, and starts the menu. It handles the input stream ending and then closes the scanner. |
| `main(args)` | Uses two console menus. It catches invalid numeric menu input and routes vehicle and parking actions to the relevant classes. |
| Admin menu options | Register, display, search, or remove vehicles and register customers through `Admin` and `VehicleRegistry`. |
| Parking menu options | Park/search/exit vehicles, show occupancy, show saved history, show total revenue, and filter history by vehicle type. |
| `parkRegisteredVehicle()` | Resolves a registration to a `Vehicle`, handles an already parked vehicle, then calls the manager. |
| `exitParkedVehicle()`, `searchParkedVehicle()` | Read a registration number, call the manager, and display the returned ticket or a message. |
| `readText()` | Prints a prompt, reads a complete line, and trims surrounding whitespace. This also lets the user enter a model name with spaces. |

## How parking allocation works

1. `Main` looks up the registered vehicle and passes the `Vehicle` object to `ParkingManager`.
2. The manager checks that the registration number, brand, and model are present, that the type is `Car` or `Bike`, and that the vehicle has no active ticket.
3. `ParkingLot` visits the floors in the order they were added. `ParkingFloor` uses nested loops to scan each row and column. A slot qualifies when it is empty and its type matches the vehicle.
4. The search returns the first qualifying `ParkingSlot`. The slot checks compatibility and availability again before storing the vehicle.
5. The manager creates a `ParkingTicket`, records the current time, and adds the ticket to its active list. The ticket links the original vehicle with the assigned slot.
6. On exit, the manager records the exit time, clears the slot, and removes the ticket from the active list. The completed ticket still contains the details of the original visit.

For example, the first three cars get `F1-01`, `F1-02`, and `F1-03`. The fourth gets `F2-01`. If all six car slots are occupied, another car is refused even if a bike space is available.

The object relationships are `Main → ParkingManager → ParkingLot → ParkingFloor → ParkingSlot`. `ParkingManager` also stores the active `ParkingTicket` objects. Each ticket holds its own `Vehicle` reference and the assigned `ParkingSlot` reference.

## Sample console output

Excerpt from the console test. Repeated menus are omitted. Prompts show what you would type in an interactive terminal. The details formatting comes from `Vehicle.displayDetails()` and may vary with Member 1’s implementation.

```text
====================================
SMART PARKING MANAGEMENT SYSTEM
====================================
1. Register Vehicle
2. Display Registered Vehicles
3. Park Vehicle
4. Exit Vehicle
5. Display Parking Status
6. Search Parked Vehicle
7. Display Active Parking Tickets
8. Exit Application
Enter your choice: 1
Enter vehicle type (Car or Bike): Car
Enter registration number: PB01AB1234
Enter brand: Toyota
Enter vehicle name (model): Fortuner
Vehicle registered successfully.

Enter your choice: 3
Enter registration number: pb01ab1234
Vehicle parked successfully.

Ticket ID: T1
Registration number: PB01AB1234
Brand: Toyota
Vehicle name: Fortuner
Vehicle type: Car
Parking slot: F1-01
Entry time: 2026-11-24T15:24:49.740694
Exit time: Vehicle still parked
Parking duration: 0 minute(s)

Enter your choice: 4
Enter registration number: pb01ab1234
Vehicle exited successfully.

Ticket ID: T1
Registration number: PB01AB1234
Brand: Toyota
Vehicle name: Fortuner
Vehicle type: Car
Parking slot: F1-01
Entry time: 2026-11-24T15:24:49.740694
Exit time: 2026-11-24T15:24:49.741674
Parking duration: 0 minute(s)
```

## Test results

Compiled all six classes with JDK 21 and temporary test definitions matching the supplied `Vehicle`, `Car`, and `Bike` signatures. Ran console scenarios with entered values and used a small temporary Java driver for checks that the menu cannot trigger directly. The test files were kept outside the project. Compilation, console runs, and class-level checks passed.

| # | Test | Observed result |
| --- | --- | --- |
| 1 | Park a car | `PB01AB1234` received `T1` in `F1-01`. |
| 2 | Park a bike | `PB01CD5678` received `T2` in `F1-04`. |
| 3 | Park the same vehicle twice | The second attempt was rejected, including a case-insensitive match. |
| 4 | Try a car in a bike slot | The slot rejected it and stayed available. A car was also refused after all car slots filled while bike slots remained. |
| 5 | Fill the first floor’s car slots | The fourth car was assigned `F2-01`. The fourth bike was assigned `F2-04` in the capacity run. |
| 6 | Fill the lot | The display showed 0 available and 12 occupied. Additional cars and bikes were rejected. |
| 7 | Exit a parked vehicle | The original ticket was returned with an exit time and removed from the active list. |
| 8 | Check the released slot | `F1-01` became available and was reused by a later entry. The completed ticket still showed its original vehicle. |
| 9 | Search for a parked vehicle | A lower-case registration lookup returned the correct ticket. |
| 10 | Search for or exit an absent vehicle | The manager returned `null`. The menu printed `Vehicle is not parked.` |
| 11 | Display slot counts | Starting counts were 12 available and 0 occupied. After two entries and one exit, they were 11 available and 1 occupied. |
| 12 | Check entry, exit, and duration | Entry was recorded with exit initially unset. Exit was recorded on departure. A test duration of 90 minutes and 30 seconds returned 90 minutes. |
| 13 | Enter invalid menu choices | `oops`, `9`, and `2147483648` produced an error and the menu continued. Ending input during registration also exited cleanly. |

Additional checks passed for duplicate floors, blank registration details, an unsupported registration type, parking an unregistered vehicle, and trying to overwrite an occupied slot.

The test table above is retained from the original Member 2 evaluation. Billing, payment, and history checks for the current source are listed in the Member 3 test section below. The actual MySQL vehicle-registry workflow still needs to be checked against the team's configured server.

## Member 3 · Billing, Payment, and History

### Billing rules

- Car parking costs **Rs. 100 per billed hour**.
- Bike parking costs **Rs. 50 per billed hour**.
- Every started hour is charged as a full hour. A stay shorter than one hour has a one-hour minimum. Exactly 60 minutes is one hour; 60 minutes and one second is two hours.
- Billing rejects blank vehicle numbers, unsupported vehicle types, and zero or negative hours. Only `Car` and `Bike` are supported.

`Billing.calculateBillableHours(entryTime, exitTime)` applies the rounding rule. `Billing` checks the vehicle number and positive hours. `RateCalculator` validates the vehicle type and returns the correct rate multiplied by the billed hours. Invalid billing input throws `ParkingException` instead of producing a zero bill.

### Payment simulation and error handling

Only `UPI`, `Cash`, and `Card` are accepted (case-insensitive). The amount must be a finite positive number. `InputValidator` checks for `null` before using text methods, so invalid input returns `false` instead of causing a `NullPointerException`.

Payment is **only a simulation**. The application does not connect to a payment gateway and does not transfer real money. A `Payment` starts with status `Pending`. `Main` validates it, saves the completed ticket/payment/history transaction, and only then calls `makePayment()` to mark it `Successful`. If validation or the database transaction fails, the payment remains pending, no history row is committed, and the vehicle remains in the active parking list.

### MySQL tables and repository classes

The current SQL script creates these Member 3 tables:

| Table | Purpose and key |
| --- | --- |
| `parking_tickets` | One completed visit per row. `id` is an auto-increment primary key; `registration_number` links to `vehicles`. It stores the ticket reference, slot, entry/exit times, billed hours, and total amount. |
| `payments` | One payment per ticket. `ticket_id` is a unique foreign key to `parking_tickets.id`. It stores amount, method, status, and payment timestamp. |
| `parking_history` | One history row per ticket. `ticket_id` is a unique foreign key to the same `parking_tickets.id`. |

`PaymentRepository` uses the existing `DatabaseConnection.getConnection()` method. It inserts the completed ticket, payment, and history record on one connection and commits them together. If any insert fails, it rolls back the transaction. `HistoryRepository` reads the saved history, filters it by `Car` or `Bike`, and calculates total simulated revenue. `ParkingHistory` displays those repository results. There is no second connection helper.

The database ticket key is the auto-increment `parking_tickets.id`. The displayed ticket reference such as `T1` is not used as the foreign key, because the in-memory ticket counter restarts when the application restarts. This keeps payment and history linked to the exact saved visit even when display references repeat.

**Team integration note:** The supplied archive had no ticket/payment/history schema and no evidence of agreed table names from Members 1 and 2. This implementation uses the names and keys listed above. Confirm these names and the `vehicles.registration_number` foreign key with the team before merging with their branches.

### Reports and menu options

The parking menu now includes:

- **Display Parking History** — shows completed visits from MySQL, including payment method and status.
- **Display Total Revenue** — sums amounts from successful simulated payments.
- **Filter History by Vehicle Type** — displays only `Car` or `Bike` visits.

Because reports read from MySQL each time, completed history and revenue remain available after the application is closed and restarted. Active parking tickets are still held in memory; an application restart does not restore vehicles that were parked but had not completed payment and exit.

### Member 3 tests

Compile the project and the simple test driver from the project root:

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac -cp "lib/*" -d out src/*.java tests/*.java
java -cp "out;lib/*" Member3Tests
```

The test driver checks null-safe validation, valid/invalid payment inputs, unsupported vehicle types, positive hours, vehicle rates, and partial-hour boundaries. It is a plain Java `main` class, so no test framework is needed. To exercise a database failure as well, run:

```powershell
java -cp "out;lib/*" Member3Tests --test-db-failure
```

That optional check uses a unique, unregistered test vehicle. It expects the save to fail and verifies that the payment remains `Pending` and the ticket remains active. It can pass when the server is unreachable or when the configured schema correctly rejects the unregistered vehicle.

**Member 3 test results**

| Check | Observed result |
| --- | --- |
| Compile all source and test classes with JDK 21 | Passed. |
| `Member3Tests` | Passed: 32 checks, including under one hour, exactly one hour, and just over one hour. |
| `Member3Tests --test-db-failure` | All 36 checks passed. The isolated database rejected an unregistered vehicle through its foreign key. Payment stayed pending and the ticket stayed active. |
| Successful MySQL save and restart | Pending on the team's MySQL server. See the local integration results above for the MariaDB run. |

To repeat the persistence check on MySQL, run `database/smart_parking.sql` and configure the existing `DatabaseConnection` with local credentials. After a successful simulated payment, close and restart the application and choose **Display Parking History** or **Display Total Revenue** to verify that the saved rows remain.

### Simple viva explanations

| Question | Easy answer |
| --- | --- |
| Why do we round up parking hours? | We charge for every started hour. This means 30 minutes costs one hour and 61 minutes costs two hours. |
| Why does `RateCalculator` throw `ParkingException`? | An unsupported vehicle type or invalid hour count must be rejected, not silently billed as zero. |
| Why is payment initially `Pending`? | The database save must finish first. Only after the transaction commits does the application show simulated success. |
| Why use a database transaction? | The ticket, payment, and history rows belong together. If one insert fails, rollback prevents a partial record. |
| Is this a real payment gateway? | No. UPI, Cash, and Card are labels for a payment simulation; no money is transferred. |
| How does the report calculate revenue? | SQL adds the amounts of rows whose payment status is `SUCCESSFUL`. |
| Why does the database use `parking_tickets.id`? | It is unique across application restarts and is the foreign key used by both payment and history rows. |

## Expected viva questions

| Question | Easy answer |
| --- | --- |
| 1. What is the difference between a class and an object here? | `ParkingSlot` is the blueprint. The space `F1-01` is an object created from that class. |
| 2. Why are fields private? | Encapsulation lets the class control how the fields are read and changed. For example, a vehicle enters a slot through `parkVehicle()`, where validation happens. |
| 3. What does `this.slotId = slotId` do? | The left side is the current object’s field. The right side is the value received by the constructor. |
| 4. Why use a 2D array for slots? | Each floor has a fixed layout of two rows and three columns. The rows represent car and bike spaces. |
| 5. Why use an `ArrayList` for tickets? | The number of parked vehicles changes, so tickets can be added and removed as vehicles arrive and leave. |
| 6. Why use `null` for an empty slot? | The slot has no `Vehicle` reference while empty. One field represents both the parked vehicle and whether the space is taken. |
| 7. How does the program choose a slot? | It scans floors in order, then scans each floor row by row, returning the first empty slot with a matching type. |
| 8. What happens when the car spaces are full and a bike slot is open? | The car cannot use the bike slot. The search returns `null` and the menu prints that no car slot is available. |
| 9. How does the code prevent duplicate parking? | It searches the active ticket list for the same registration number before assigning a slot. |
| 10. Why use `equalsIgnoreCase()`? | It compares the contents of two registration strings while treating uppercase and lowercase letters as equal. |
| 11. What happens when a vehicle exits? | The manager sets the ticket’s exit time, frees its slot, removes the active ticket, and returns the completed ticket. |
| 12. Why does the ticket store the vehicle as well as the slot? | A later vehicle can take the same slot. The ticket’s `vehicle` field still identifies the original visit. |
| 13. How is the duration calculated for a car that is still parked? | The ticket uses the current time as the end time and computes the whole minutes since entry. |
| 14. How are ticket IDs generated? | The manager joins `T` with `ticketCounter`. The counter increases after a successful entry. |
| 15. Why can a `Vehicle` variable hold a `Car` or a `Bike`? | Both classes extend `Vehicle`. This is polymorphism, so the parking code works with either subclass through the same parent type. |
| 16. Where is method overriding used? | `Car` and `Bike` each implement `Vehicle.getVehicleType()` with their own return value. |
| 17. Where is composition used? | A floor contains six slot objects. A lot groups floor objects. |
| 18. What happens when the user types letters for the menu choice? | `Integer.parseInt()` throws `NumberFormatException`. The catch block shows an error and the loop asks again. |
| 19. What does `break` do in the menu? | It ends the current `switch` case. The menu loop then asks for another choice. |
| 20. What happens to the data when the program closes? | Vehicle/customer records and completed ticket/payment/history records are stored in MySQL. Active parking tickets are in memory and are not restored after a restart. |
