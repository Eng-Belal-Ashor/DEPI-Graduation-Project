# co-workspace: Software Testing Graduation Project

Quality assurance cycle for [co-workspace.tech](https://co-workspace.tech/), a multi-branch café management platform: shifts, sessions, orders, invoices, stock and roles.

291 manual and API test cases, 8 automated Selenium scenarios, and 33 documented defects, produced as a DEPI graduation project executed by ITC, group `ITC_GHR5_SWD6_S1`, December 2026.

## Overview

The co-workspace admin platform was tested on staging from 29 November to 11 December 2026, across the web UI, the REST API and four user roles. 288 of the 291 designed cases were executed: 249 passed (86.5%), 39 failed, and 33 defect reports were written up (1 critical, 7 high, 14 medium, 11 low). The defects that mattered were missing input validation and UI/API contract gaps rather than broken business logic.

## What was tested

| Area | Coverage |
| --- | --- |
| Authentication & RBAC | Login for four role types, route protection, role redirects |
| Shifts & cash | Opening and closing a shift, opening and closing cash, shortage and overage |
| Sessions & orders | Table sessions, orders, invoice pricing |
| Products & stock | Catalog add and edit, stock thresholds, low-stock alerts |
| Users & roles | Owner, Admin, Cashier and custom-role employees across branches |
| Dashboard & customers | Cross-branch dashboard, customer endpoints |
| REST API | 6 endpoints: sessions, employees, shifts, dashboard, customers |

Out of scope: the native iOS and Android apps, the third-party payment gateway, load, stress and penetration testing, and the accessibility and visual design audit.

## Tech stack & tools

- **Test cases:** Google Sheets (291 cases in 22 story suites)
- **Bug reports:** a shared Google Docs document
- **API testing:** Postman
- **Automation:** Java, Selenium WebDriver, TestNG, Maven
- **IDE:** IntelliJ IDEA
- **Reporting:** ExtentReports (HTML) plus a plain-text run log
- **Environment:** Chrome on Windows against the staging build, with the REST API at `api.co-workspace.tech`

## Test approach

**Manual (UI).** Risk-based black-box testing, money and tenancy first: shift cash, order pricing and cross-branch scoping got the deepest cases. Design techniques: equivalence partitioning, boundary value analysis, decision tables, state transition and use-case testing, plus error guessing on negative input. Every failure was logged with expected and actual results in the test case sheet and retested after the fix.

**API.** 109 cases over 6 endpoints in a Postman collection, using a bearer token per role (Owner, Admin, Cashier). Status codes were checked against the contract (200, 400, 401, 403, 404, 422), response bodies and workspace scoping were verified, and negative cases covered missing tokens, invalid tokens, missing headers and malformed ids.

**Automation.** Page Object Model with Selenium and TestNG, run locally from IntelliJ:

- A `BaseTest` plus 8 TestNG scenario classes (2 per team member), with assertions on every step.
- Page objects: `BasePage` extended by one class per page (login, layout/sidebar, branches, roles, employees, products, notifications, customers, invoices, sessions, shifts).
- Utilities: Chrome WebDriver and `WebDriverWait` with a 10 s timeout; Maven for the build.
- Reporting: one ExtentReports HTML file per run, every step with pass/fail and its measured time, plus a plain-text run log (`e2e-report.txt`).

## Results

| Metric | Result |
| --- | --- |
| Test cases designed | 291 in 22 story suites |
| Executed | 288 (2 not applicable, 1 under review) |
| Passed | 249 |
| Failed | 39 |
| Pass rate | 86.5% (target 85%) |
| Defect reports | 33: 1 critical, 7 high, 14 medium, 11 low |
| API cases | 109 over 6 endpoints: 86 passed, 23 failed |
| Automated scenarios | 8: 8 of 8 passed in two consecutive runs (70 steps, 4m 24s) |
| Automation coverage | 2.7% (8 of the 291 cases) |
| Requirement coverage | 100% (22 of 22 story suites) |
| Defect density | 11.3 per 100 cases |

Defects by area: 12 of the 33 sit in Employees & Users, 7 of them create-employee contract bugs. The critical defect was a session created with both client and visitor empty; the high-severity set includes duplicate product names and a shift closed with a decimal `end_cash`.

## Artifacts

- **Test case sheet** (Google Sheets): 291 cases in 22 suites, with steps, expected results, actual results and status.
- **Bug report document** (Google Docs): 33 reports with severity, priority, steps to reproduce and evidence.
- **Postman collection**: 109 API cases over 6 endpoints, with a staging environment and per-role tokens.
- **Automation suite**: https://github.com/Eng-Belal-Ashor/DEPI-Graduation-Project

The sheet, bug report and Postman collection are internal project documents and are not published in this repository.

## How to run the automation

Prerequisites: a Java JDK, Maven, and Google Chrome.

1. Clone the repository and open it in IntelliJ IDEA as a Maven project, letting Maven download Selenium, TestNG and ExtentReports (or run a Maven build from the command line).
2. Point the tests at the staging environment and set the test account they sign in with. Credentials are not committed to the repository; supply them in your own local configuration.
3. Run the TestNG scenario classes, either from IntelliJ with the TestNG runner or through Maven.
4. After a run, open the generated ExtentReports HTML report, or read the plain-text run log, to check each step's pass/fail and timing.

Some flows depend on site state: a session cannot be opened without an open shift, so the suite opens a shift as test setup before the session flow.

## Team

| Member | Modules | Scope |
| --- | --- | --- |
| Belal Ashour | Auth, Employees, Shifts | Manual, Automation, API |
| Abd-Elrahman Bahaa | Dashboard, Sessions, API | Manual, Automation, API |
| Yousef Diaa | Products, Notifications | Manual, Automation, API |
| Rawda Ayman| Shifts, Orders, Sessions | Manual, Automation, API |

Supervisor: Eng. Basil.

## Notes

Performance testing and CI were not executed in this cycle: the Selenium suite is run locally, and the CI pipeline is planned for the next cycle.
