# MoneyMap LK Product Specification

## 1. App Overview

MoneyMap LK is a Personal Finance Management System designed for an SE3092 Android assignment. The application helps a Sri Lankan user understand daily spending, track irregular income, manage freelance invoices, monitor recurring payments, and save toward a specific financial goal.

The app uses the MoneyMap LK visual direction as the base and improves the experience with selected FInsight-inspired ideas:

- Safe-to-Spend dashboard card
- Separate Add Income flow
- Invoice tracking
- Smart insight cards

The main purpose of MoneyMap LK is to make personal cash flow visible. Instead of only recording transactions, the app should help the user answer practical questions such as:

- How much can I safely spend this week?
- Which payments are coming soon?
- Which freelance invoices still need follow-up?
- Am I on track to buy the MacBook Pro M4?

## 2. Target User

The target user is Kavindu Silva, a junior software engineer living in Colombo, Sri Lanka.

Kavindu earns from multiple sources:

- Monthly salary
- Freelance software projects
- Google AdSense revenue in USD
- Crypto-related income

His financial life is irregular compared with a user who only receives a fixed monthly salary. Some income arrives monthly, some arrives after client approval, some depends on exchange rates, and some is harder to predict.

Kavindu's main financial goal is to save for a MacBook Pro M4 worth LKR 490,000.

## 3. Problem Analysis

Kavindu's financial problems are mostly caused by low visibility and irregular timing.

Irregular income makes it difficult for him to know whether he can spend freely or should hold back. Freelance payments may arrive late, AdSense income is received in USD, and crypto income may vary. This makes a simple monthly budget less useful.

Expense invisibility is another issue. Small daily expenses such as food, transport, subscriptions, mobile reloads, and online purchases can reduce available money without Kavindu noticing until the end of the month.

Freelance invoice follow-ups are easy to forget. If Kavindu does not track invoice status, due dates, and client payments, he may delay follow-ups and create cash flow problems.

Recurring payments also create risk. Subscriptions, cloud tools, mobile packages, and other repeated payments may be forgotten until money is deducted.

The MacBook Pro M4 goal requires consistent saving. Without a clear savings progress view, Kavindu may know the target amount but not know whether his current habits are moving him toward it.

## 4. Why Previous Tools Failed

Generic finance apps often assume predictable monthly income. They are useful for simple salary-based budgeting but do not handle Kavindu's mixed income pattern clearly.

Spreadsheet-based tracking gives flexibility but requires too much manual effort. It is easy to forget updates, and spreadsheets do not naturally provide mobile reminders, dashboard summaries, or smart insights.

Banking apps show account balances and transaction history, but they do not combine salary, freelance invoices, USD AdSense income, crypto income, personal goals, and upcoming payments in one personal finance workflow.

Invoice tools are usually separate from personal expense trackers. This separation means Kavindu may track client payments in one place and personal spending in another, making it harder to understand his real safe-to-spend amount.

Most tools show what already happened. MoneyMap LK should focus on what Kavindu can do next: reduce spending, follow up on an invoice, prepare for a recurring payment, or save more toward the MacBook goal.

## 5. Core User Flows

### 5.1 Sign In and Account Access

Kavindu opens the app and signs in using Firebase Authentication. After successful authentication, he is taken to the dashboard. His financial records are stored in Firestore under his user account.

### 5.2 View Dashboard

Kavindu opens the dashboard to see a quick financial summary. The dashboard shows total balance, monthly income, monthly expenses, Safe-to-Spend amount, MacBook savings progress, upcoming recurring payments, pending invoices, and smart insight cards.

### 5.3 Add Expense

Kavindu records an expense by entering the amount, category, date, payment method, and optional note. The app saves the expense to Firestore and updates dashboard totals.

### 5.4 Add Income

Kavindu uses a separate Add Income flow to record salary, freelance income, AdSense income, or crypto income. The flow supports income source, amount, currency, received date, and note.

### 5.5 Track Freelance Invoice

Kavindu creates an invoice record with client name, project name, invoice amount, due date, status, and follow-up note. He can mark invoices as pending, overdue, or paid. Paid invoices can be reflected as income.

### 5.6 Manage Recurring Payments

Kavindu adds recurring payments such as subscriptions, mobile packages, software tools, or cloud services. The app shows upcoming payments and includes them when calculating the Safe-to-Spend amount.

### 5.7 Track Savings Goal

Kavindu views progress toward the MacBook Pro M4 goal of LKR 490,000. He can add savings contributions and see remaining amount, saved percentage, and estimated progress.

### 5.8 Review Smart Insights

Kavindu reviews smart insight cards that highlight useful patterns, such as high spending categories, overdue invoices, upcoming payments, or lower-than-usual savings progress.

## 6. Final Screen List



1. Splash screen
2. Login screen
3. Register screen
4. Dashboard screen
5. Transactions screen
6. Add Expense screen
7. Add Income screen
8. Invoice Tracking screen
9. Add or Edit Invoice screen
10. Recurring Payments screen
11. Add or Edit Recurring Payment screen
12. Savings Goal screen
13. Insights screen
14. Profile or Settings screen

## 7. Functional Requirements

### Authentication

- The app shall allow users to register using Firebase Authentication.
- The app shall allow users to log in using Firebase Authentication.
- The app shall allow users to log out.
- The app shall restrict financial data access to the authenticated user.

### Dashboard

- The app shall display a dashboard summary after login.
- The app shall show total income, total expenses, and current balance.
- The app shall show a Safe-to-Spend card.
- The app shall show MacBook savings goal progress.
- The app shall show pending or overdue invoice summaries.
- The app shall show upcoming recurring payment summaries.
- The app shall show smart insight cards.

### Expense Management

- The app shall allow users to add expenses.
- The app shall allow users to view expenses.
- The app shall allow users to categorize expenses.
- The app shall save expense records in Firestore.

### Income Management

- The app shall provide a separate Add Income flow.
- The app shall support salary, freelance, AdSense, crypto, and other income types.
- The app shall support LKR and USD income entries.
- The app shall save income records in Firestore.

### Invoice Tracking

- The app shall allow users to create freelance invoice records.
- The app shall store client name, project name, amount, due date, status, and notes.
- The app shall allow invoice status updates.
- The app shall highlight overdue invoices.
- The app shall allow paid invoices to be considered income.

### Recurring Payments

- The app shall allow users to create recurring payment records.
- The app shall display upcoming recurring payments.
- The app shall include upcoming payments in Safe-to-Spend calculations.

### Savings Goal

- The app shall include a MacBook Pro M4 savings goal with a target of LKR 490,000.
- The app shall allow users to add savings contributions.
- The app shall show saved amount, remaining amount, and progress percentage.

### Smart Insights

- The app shall show basic insight cards based on stored records.
- The app shall identify overdue invoices.
- The app shall identify upcoming recurring payments.
- The app shall highlight high expense categories.
- The app shall highlight savings progress toward the MacBook goal.

## 8. Non-Functional Requirements

- The app shall be developed using Kotlin.
- The app shall use Jetpack Compose for the user interface.
- The app shall follow an MVVM architecture.
- The app shall use Firebase Authentication for user login and registration.
- The app shall use Cloud Firestore for storing user finance data.
- The app shall provide a clean and simple mobile-first interface.
- The app shall load dashboard data within an acceptable time for normal mobile use.
- The app shall avoid exposing one user's data to another user.
- The app shall use readable code organization suitable for an academic Android assignment.
- The app shall be understandable during demonstration and evaluation.

## 9. Assignment Constraints

- The project must be implemented in Kotlin.
- The user interface must be built with Jetpack Compose.
- The application must follow MVVM principles.
- Firebase Authentication must be used for authentication.
- Cloud Firestore must be used for persistent data storage.
- The scope must be realistic for an SE3092 Android assignment.
- Version 1 should prioritize working core finance flows over advanced automation.
- The application should be demonstrable with seeded or manually entered test data.

## 10.Feature Scope

 
- Firebase user registration and login
- Compose-based dashboard
- Safe-to-Spend dashboard card
- Add and view expenses
- Separate Add Income flow
- Basic income source tracking
- Freelance invoice tracking
- Recurring payment tracking
- MacBook Pro M4 savings goal tracking
- Firestore storage for user-specific records
- Basic smart insight cards
- MVVM structure with screens, ViewModels, repositories, and data models

The Safe-to-Spend value   use a simple calculation:

Safe-to-Spend = current balance - upcoming recurring payments - planned savings allocation

 