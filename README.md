BDD-Selenium + RestAssured Automation Framework
(API + UI Automation using Cucumber)

PROJECT OVERVIEW

This project is a BDD-based automation framework built using:

Java 17

Maven

Cucumber (BDD)

Selenium WebDriver (UI)

RestAssured (API)

JUnit 4

Log4j (Logging)

Allure (Reporting)

It contains both UI and API automation in a single structured framework.

The API part covers the following scenarios:

Case1
Send POST request to Login endpoint with invalid credentials and validate error message.

Case2
Send POST request to Create Agency endpoint without token and validate authentication error.

Case3
Login → Extract token → Create agency with Bearer token → Extract id → Get by id → Validate response matches create payload.

PROJECT STRUCTURE

src
└─ test
├─ java
│ ├─ org.example.stepdefinitions → Cucumber step definitions
│ ├─ org.example.api → API utilities (spec, endpoints, assertions, context, utils)
│ ├─ org.example.hooks → Hooks for @ui and @api
│ └─ org.example.runner → Cucumber runner classes
└─ resources
├─ features
│ ├─ ui → UI feature files
│ └─ api → API feature files
├─ config.properties → Framework configuration
└─ log4j.properties → Logging configuration

CONFIGURATION

Important file:

src/test/resources/config.properties

Example:

browser=chrome
baseUrl=https://www.automationexercise.com/

implicitWait=10

api.baseUrl=https://automation-backend-ec08fe65847a.herokuapp.com

api.testName=Sereen
api.testEmail=sereen@example.com

IMPORTANT FOR CASE 3

For Case3 (Create Agency with token), the framework uses placeholders:

YOUR_NAME
YOUR_EMAIL

These are dynamically replaced using values from config.properties:

api.testName
api.testEmail

If you want to run the test with your own details, update:

api.testName=Your Full Name
api.testEmail=your_email@example.com

Make sure api.baseUrl contains the protocol:

Correct:
api.baseUrl=https://automation-backend-ec08fe65847a.herokuapp.com

HOW TO RUN THE PROJECT

Option 1: Run from IntelliJ

Open project in IntelliJ.

Allow Maven dependencies to download.

Navigate to feature file:
src/test/resources/features/api
or
src/test/resources/features/ui

Right-click → Run.

You can also run the Cucumber runner class directly.

Option 2: Run using Maven (Command Line)

Run all tests:

mvn clean test

Run only API tests:

mvn clean test -Dcucumber.filter.tags="@api"

Run only UI tests:

mvn clean test -Dcucumber.filter.tags="@ui"

LOGS & REPORTS

Logs:
logs/test.log

Screenshots (UI failures only):
logs/screenshot/

Allure Report:

Generate report:
mvn allure:report

Serve report:
mvn allure:serve

ASSIGNMENT COVERAGE

Case1
POST /auth/login with invalid credentials
Validate response message: "Invalid credentials"

Case2
POST /agencies/add without token
Validate response message: "Please authenticate"

Case3
POST /auth/login with valid credentials
Extract access token
POST /agencies/add with Bearer token
Extract agency id
GET /agencies/{id}
Validate returned fields match created payload

AUTHOR

Sereen
QA Engineer
https://github.com/sereensaud
https://www.linkedin.com/in/sereen-saud/

THANK YOU!