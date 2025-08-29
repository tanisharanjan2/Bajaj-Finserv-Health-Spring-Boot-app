# BFH Qualifier Spring Boot App

Runs on startup. Does the following only:
1. POST to generate webhook and token.
2. Determines question by last two digits of `regNo`.
3. Expects you to solve the SQL and set `app.finalQuery` in `application.properties`.
4. POST your `finalQuery` to the submission endpoint with `Authorization=<accessToken>` header.

No controllers are exposed.

## Configure
Edit `src/main/resources/application.properties`:
```
app.name=Tanisha Ranjan
app.regNo=22BCE7027
app.email=ranjantanisha26@gmail.com
app.finalQuery=SELECT
  p.amount AS SALARY,
  CONCAT(e.first_name, ' ', e.last_name) AS NAME,
  FLOOR(DATEDIFF(p.payment_time, e.dob) / 365.25) AS AGE,
  d.department_name AS DEPARTMENT_NAME
FROM payments p
JOIN employee e ON p.emp_id = e.emp_id
JOIN department d ON e.department = d.department_id
WHERE DAY(p.payment_time) <> 1
  AND p.amount = (
    SELECT MAX(amount)
    FROM payments
    WHERE DAY(payment_time) <> 1
  );    # after solving
```

## Build
Requires Maven and Internet.
```
mvn -q -e -DskipTests package
```
The runnable jar will be at `target/qualifier-0.0.1-SNAPSHOT.jar`.

## Run
```
java -jar target/qualifier-0.0.1-SNAPSHOT.jar
```
