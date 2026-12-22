# Project structure

`src/test/java` mirrors the folder structure of `src/main/java`.

- The base package is `com`.
- A test goes in the same package as the class it tests: `src/main/java/com/BookingSystemApplication.java` is tested by `src/test/java/com/BookingSystemApplicationTests.java`.
- When a main class moves or is renamed, move or rename its test in the same change.
- Test support classes go in the folder of what they stand in for or support.
- Acceptance tests go through HTTP, so they go in `com/controller`. Only shared acceptance test base classes and the application-level classes stay in `com`.
