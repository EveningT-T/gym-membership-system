# GYM TRACK

GYM TRACK is a JavaFX desktop app for managing gym members, membership plans, payments, and attendance. It includes an administrator sign-in, a dashboard and reports, configurable expiration warnings, and Light/Dark themes. App data is stored locally in a Microsoft Access database.

## Folder Structure

- `src`: Java source code, FXML views, and stylesheets
- `lib`: JavaFX and database dependencies
- `target`: compiled application classes and resources
- `data`: local Access database

## Dependency Management

The project uses JavaFX for its desktop interface and UCanAccess to connect to the Access database. The VS Code launch configuration is named **Launch GymTracker**.

## Application Data

The application creates `data/GymMembership.accdb` on first launch. Create the first administrator account from the sign-in screen; there are no default credentials. Members, plans, payments, attendance, accounts, and settings are stored in this database. Dark mode is the default theme.
