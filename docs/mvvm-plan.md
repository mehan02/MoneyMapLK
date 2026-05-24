# MoneyMap LK MVVM Architecture Plan

## 1. Architecture Overview

MoneyMap LK should use a Single Activity architecture with Jetpack Compose. `MainActivity.kt` should host the Compose content, app theme, and Navigation Compose graph. Screens should be written as composable functions, while data loading, validation, calculations, and Firebase access should stay outside the composables.

The main data flow is:

```text
Composable UI -> ViewModel -> Repository -> Firebase Auth / Firestore
```

Responsibilities:

- Composable UI displays state and sends user events.
- ViewModel owns screen state, validation, loading flags, error messages, and coroutine jobs.
- Repository hides Firebase implementation details from the ViewModel.
- Firebase Authentication manages login, registration, current user, and logout.
- Firebase Firestore stores profile, transactions, goals, recurring payments, invoices, and monthly summaries.

Recommended implementation style:

- Use `StateFlow` for screen state.
- Use Kotlin Coroutines for asynchronous Firebase operations.
- Use Navigation Compose for route-based navigation.
- Use Hilt dependency injection if practical for repositories, Firebase instances, and ViewModels.
- Keep the UI reactive: Firestore snapshot listeners or repository flows should update dashboard and list screens in near real time.

The app should not use XML layouts. All screens should be built in Compose.

## 2. Package Structure

Use the following package structure:

```text
com.example.moneymaplk
├── MainActivity.kt
├── core
│   ├── navigation
│   ├── ui
│   ├── util
│   └── theme
├── data
│   ├── model
│   ├── repository
│   ├── firebase
│   └── mapper
├── domain
│   ├── model
│   └── usecase
└── presentation
    ├── auth
    ├── setup
    ├── dashboard
    ├── transaction
    ├── goals
    ├── reports
    ├── recurring
    ├── invoices
    └── profile
```

Package responsibilities:

- `core.navigation`: App routes, navigation graph, bottom navigation destinations, and navigation helper functions.
- `core.ui`: Shared Compose components such as loading indicators, empty states, error cards, MoneyMap buttons, amount cards, and section headers.
- `core.util`: Date formatting, month ID generation, currency formatting, validation helpers, and result wrappers.
- `core.theme`: Compose theme, colors, typography, and shapes.
- `data.model`: Firestore DTOs that closely match stored documents.
- `data.repository`: Repository implementations that call Firebase services.
- `data.firebase`: Firebase Auth and Firestore references, collection path helpers, and Firebase-specific utilities.
- `data.mapper`: Mapping between Firestore DTOs and domain models.
- `domain.model`: App-facing business models such as `Transaction`, `Goal`, and `Invoice`.
- `domain.usecase`: Optional reusable business logic such as calculating Safe-to-Spend or validating transaction input.
- `presentation.*`: Screens, ViewModels, UI state classes, and UI events for each feature area.

## 3. Screen List

MoneyMap LK Version 1 should include these Compose screens:

- `SplashScreen`: Checks authentication state and decides whether to navigate to login, setup, or dashboard.
- `LoginScreen`: Allows existing users to sign in with Firebase Authentication.
- `RegisterScreen`: Allows new users to create an account with Firebase Authentication.
- `FinancialSetupScreen`: Captures first-time setup values such as default currency, monthly salary, planned savings allocation, safe-to-spend buffer, and supported currencies.
- `DashboardScreen`: Shows Safe-to-Spend, balance, monthly income, monthly expenses, MacBook goal progress, upcoming recurring payments, invoice alerts, and insight cards.
- `AddTransactionScreen`: Adds income or expense records, including salary, freelance, AdSense, crypto, investment, refund, and other income sources.
- `TransactionListScreen`: Displays income and expense history with filtering by month, type, category, and spending behavior.
- `GoalScreen`: Shows and updates the MacBook Pro M4 savings goal worth LKR 490,000.
- `ReportsAnalyticsScreen`: Shows monthly reports, income by source, expense by category, committed vs discretionary spending, and recurring spending.
- `RecurringPaymentsScreen`: Manages subscriptions and recurring payments that affect Safe-to-Spend.
- `InvoiceScreen`: Manages freelance invoices with `PAID`, `UNPAID`, and `OVERDUE` status.
- `ProfileScreen`: Displays profile, financial setup, default currency, logout, and basic settings.

## 4. ViewModel Plan

### AuthViewModel

Responsibility:

- Manage Firebase Authentication login, registration, logout, and current-user checks.
- Create the initial user profile document after registration.
- Decide whether a user is authenticated.

State:

- `isLoading`
- `currentUserId`
- `isAuthenticated`
- `email`
- `password`
- `displayName`
- `errorMessage`
- `validationErrors`

### SetupViewModel

Responsibility:

- Load and save `users/{userId}` profile and financial setup data.
- Store default currency, supported currencies, salary baseline, planned savings allocation, safe-to-spend buffer, and financial month start day.
- Determine whether setup is complete.

State:

- `isLoading`
- `isSaving`
- `profile`
- `defaultCurrency`
- `monthlySalaryLkr`
- `plannedSavingsAllocationLkr`
- `safeToSpendBufferLkr`
- `financialMonthStartDay`
- `isSetupComplete`
- `errorMessage`
- `validationErrors`

### DashboardViewModel

Responsibility:

- Load dashboard data for the current month.
- Observe transactions, recurring payments, invoices, goals, and monthly summaries.
- Calculate or expose Safe-to-Spend, income, expenses, balance, goal progress, invoice alerts, and insight cards.
- Keep the dashboard updated when Firestore data changes.

State:

- `isLoading`
- `currentMonthId`
- `monthlySummary`
- `safeToSpendLkr`
- `totalIncomeLkr`
- `totalExpenseLkr`
- `currentBalanceLkr`
- `upcomingRecurringPayments`
- `pendingInvoices`
- `overdueInvoices`
- `macBookGoal`
- `insightCards`
- `errorMessage`
- `isEmpty`

### TransactionViewModel

Responsibility:

- Add income and expense records to `users/{userId}/transactions`.
- Support `INCOME` and `EXPENSE` transaction types.
- Support salary, freelance, AdSense, crypto, investment, refund, and other income sources.
- Support LKR and USD using `originalAmount`, `originalCurrency`, `exchangeRateToLkr`, and `convertedAmountLkr`.
- Track committed, discretionary, and recurring spending flags.
- Load and filter transaction lists.

State:

- `isLoading`
- `isSaving`
- `transactions`
- `selectedMonthId`
- `selectedType`
- `selectedCategory`
- `formType`
- `formAmount`
- `formCurrency`
- `formExchangeRateToLkr`
- `formIncomeSource`
- `formCategory`
- `formIsCommitted`
- `formIsDiscretionary`
- `formIsRecurring`
- `errorMessage`
- `validationErrors`
- `isEmpty`

### GoalViewModel

Responsibility:

- Load and update savings goals from `users/{userId}/goals`.
- Manage the MacBook Pro M4 savings goal.
- Calculate remaining amount and progress percentage.
- Record savings contribution updates.

State:

- `isLoading`
- `isSaving`
- `goal`
- `targetAmountLkr`
- `savedAmountLkr`
- `remainingAmountLkr`
- `progressPercentage`
- `contributionAmountLkr`
- `errorMessage`
- `validationErrors`

### ReportsViewModel

Responsibility:

- Load `monthlySummaries` and transaction aggregates.
- Show income vs expense, income by source, expense by category, committed vs discretionary spending, and recurring spending.
- Support month-based report selection.

State:

- `isLoading`
- `selectedMonthId`
- `monthlySummary`
- `availableMonths`
- `incomeBySource`
- `expenseByCategory`
- `committedSpendingLkr`
- `discretionarySpendingLkr`
- `recurringSpendingLkr`
- `errorMessage`
- `isEmpty`

### RecurringPaymentViewModel

Responsibility:

- Create, update, delete, and list recurring payments from `users/{userId}/recurringPayments`.
- Track subscriptions, work tools, mobile packages, and other repeated costs.
- Feed upcoming committed payments into the dashboard Safe-to-Spend calculation.

State:

- `isLoading`
- `isSaving`
- `recurringPayments`
- `upcomingPayments`
- `formTitle`
- `formAmount`
- `formCurrency`
- `formExchangeRateToLkr`
- `formFrequency`
- `formNextDueDate`
- `formIsCommitted`
- `formIsDiscretionary`
- `errorMessage`
- `validationErrors`
- `isEmpty`

### InvoiceViewModel

Responsibility:

- Create, update, and list freelance invoices from `users/{userId}/invoices`.
- Support invoice statuses `PAID`, `UNPAID`, and `OVERDUE`.
- Highlight invoices needing follow-up.
- Link paid invoices to freelance income transactions when needed.

State:

- `isLoading`
- `isSaving`
- `invoices`
- `paidInvoices`
- `unpaidInvoices`
- `overdueInvoices`
- `formClientName`
- `formProjectName`
- `formAmount`
- `formCurrency`
- `formExchangeRateToLkr`
- `formDueDate`
- `formStatus`
- `formFollowUpNote`
- `errorMessage`
- `validationErrors`
- `isEmpty`

### ProfileViewModel

Responsibility:

- Load user profile data.
- Update profile and financial preferences.
- Trigger logout through `AuthRepository`.
- Show account and assignment-demo friendly settings.

State:

- `isLoading`
- `isSaving`
- `profile`
- `displayName`
- `email`
- `city`
- `occupation`
- `defaultCurrency`
- `supportedCurrencies`
- `errorMessage`
- `validationErrors`

## 5. Repository Plan

### AuthRepository

Responsibility:

- Wrap Firebase Authentication.
- Register users.
- Sign users in.
- Sign users out.
- Expose current authenticated user ID.
- Provide an auth-state flow if practical.

### UserRepository

Responsibility:

- Read and write `users/{userId}`.
- Create the first profile document after registration.
- Save financial setup data.
- Check whether a user has completed setup.

### TransactionRepository

Responsibility:

- Read and write `users/{userId}/transactions`.
- Query transactions by month, type, category, income source, committed flag, discretionary flag, and recurring flag.
- Convert Firestore snapshots into `Transaction` domain models.
- Support real-time transaction listeners for dashboard and transaction list screens.

### GoalRepository

Responsibility:

- Read and write `users/{userId}/goals`.
- Provide the active MacBook Pro M4 goal.
- Update saved amount, remaining amount, and progress percentage.

### RecurringPaymentRepository

Responsibility:

- Read and write `users/{userId}/recurringPayments`.
- Query active upcoming recurring payments.
- Query committed and discretionary recurring payments.
- Support dashboard calculations for upcoming obligations.

### InvoiceRepository

Responsibility:

- Read and write `users/{userId}/invoices`.
- Query invoices by status.
- Query unpaid and overdue invoices for dashboard insight cards.
- Update invoice status and optionally link paid invoices to transaction records.

### SummaryRepository

Responsibility:

- Read and write `users/{userId}/monthlySummaries`.
- Provide monthly dashboard summaries.
- Recalculate or store summary values after transactions, goals, invoices, or recurring payments change.
- Support reports and analytics screens with fast monthly reads.

## 6. Data Models

### UserProfile

Fields:

- `uid: String`
- `displayName: String`
- `email: String`
- `city: String?`
- `occupation: String?`
- `defaultCurrency: String`
- `supportedCurrencies: List<String>`
- `monthlySalaryLkr: Double?`
- `plannedSavingsAllocationLkr: Double`
- `safeToSpendBufferLkr: Double`
- `financialMonthStartDay: Int`
- `createdAt`
- `updatedAt`

### MoneyAmount

Fields:

- `originalAmount: Double`
- `originalCurrency: String`
- `exchangeRateToLkr: Double`
- `convertedAmountLkr: Double`

### Transaction

Fields:

- `transactionId: String`
- `userId: String`
- `type: TransactionType`
- `title: String`
- `category: String`
- `incomeSource: IncomeSource?`
- `money: MoneyAmount`
- `transactionDate`
- `monthId: String`
- `paymentMethod: String?`
- `note: String?`
- `isCommitted: Boolean`
- `isDiscretionary: Boolean`
- `isRecurring: Boolean`
- `recurringPaymentId: String?`
- `invoiceId: String?`
- `createdAt`
- `updatedAt`

### Goal

Fields:

- `goalId: String`
- `userId: String`
- `name: String`
- `description: String?`
- `targetAmountLkr: Double`
- `savedAmountLkr: Double`
- `remainingAmountLkr: Double`
- `progressPercentage: Double`
- `targetDate`
- `priority: String?`
- `isActive: Boolean`
- `createdAt`
- `updatedAt`

### RecurringPayment

Fields:

- `paymentId: String`
- `userId: String`
- `title: String`
- `category: String`
- `money: MoneyAmount`
- `frequency: String`
- `nextDueDate`
- `lastPaidDate`
- `paymentMethod: String?`
- `isActive: Boolean`
- `isCommitted: Boolean`
- `isDiscretionary: Boolean`
- `isRecurring: Boolean`
- `autoCreateTransaction: Boolean`
- `note: String?`
- `createdAt`
- `updatedAt`

### Invoice

Fields:

- `invoiceId: String`
- `userId: String`
- `clientName: String`
- `projectName: String`
- `invoiceNumber: String?`
- `status: InvoiceStatus`
- `money: MoneyAmount`
- `issuedDate`
- `dueDate`
- `paidDate`
- `followUpDate`
- `followUpNote: String?`
- `linkedTransactionId: String?`
- `createdAt`
- `updatedAt`

### MonthlySummary

Fields:

- `monthId: String`
- `userId: String`
- `totalIncomeLkr: Double`
- `totalExpenseLkr: Double`
- `balanceChangeLkr: Double`
- `committedSpendingLkr: Double`
- `discretionarySpendingLkr: Double`
- `recurringSpendingLkr: Double`
- `upcomingRecurringPaymentsLkr: Double`
- `plannedSavingsAllocationLkr: Double`
- `safeToSpendLkr: Double`
- `incomeBySource: Map<String, Double>`
- `expenseByCategory: Map<String, Double>`
- `pendingInvoiceCount: Int`
- `overdueInvoiceCount: Int`
- `pendingInvoiceAmountLkr: Double`
- `overdueInvoiceAmountLkr: Double`
- `goalSavedAmountLkr: Double?`
- `goalProgressPercentage: Double?`
- `insights: List<InsightCard>`
- `lastCalculatedAt`
- `createdAt`
- `updatedAt`

### InsightCard

Fields:

- `type: String`
- `title: String`
- `message: String`
- `severity: String`
- `relatedRoute: String?`
- `relatedDocumentId: String?`

Recommended enums:

- `TransactionType`: `INCOME`, `EXPENSE`
- `IncomeSource`: `SALARY`, `FREELANCE`, `ADSENSE`, `CRYPTO`, `INVESTMENT`, `REFUND`, `OTHER`
- `InvoiceStatus`: `PAID`, `UNPAID`, `OVERDUE`
- `CurrencyCode`: `LKR`, `USD`

## 7. Navigation Graph

MoneyMap LK should use Navigation Compose with one app-level navigation graph hosted by `MainActivity`.

Auth flow:

```text
Splash -> Login/Register -> FinancialSetup -> Dashboard
```

Main flow:

```text
Dashboard -> TransactionList
Dashboard -> AddTransaction
Dashboard -> Goal
Dashboard -> ReportsAnalytics
Dashboard -> RecurringPayments
Dashboard -> Invoice
Dashboard -> Profile
```

Navigation behavior:

- `SplashScreen` checks auth state.
- If no Firebase user exists, navigate to `LoginScreen`.
- `LoginScreen` can navigate to `RegisterScreen`.
- `RegisterScreen` creates the account and then navigates to `FinancialSetupScreen`.
- If an existing authenticated user has no completed setup, navigate to `FinancialSetupScreen`.
- If setup is complete, navigate to `DashboardScreen`.
- `DashboardScreen` is the main home screen after setup.
- Logout clears the back stack and returns to `LoginScreen`.

Suggested route names:

- `splash`
- `login`
- `register`
- `financial_setup`
- `dashboard`
- `transactions`
- `add_transaction`
- `goal`
- `reports`
- `recurring_payments`
- `invoices`
- `profile`

## 8. State Management Rules

- ViewModels must expose immutable `StateFlow` values to the UI.
- Mutable state should remain private inside the ViewModel.
- Composables should observe state using lifecycle-aware collection.
- Composables should send user actions as events to the ViewModel.
- No raw mutable state should be exposed from ViewModels.
- No Firebase Authentication calls should be made directly from Composables.
- No Firestore calls should be made directly from Composables.
- No business logic should live in Composables.
- Validation should happen in ViewModels or use cases.
- Currency conversion and Safe-to-Spend calculation should happen in ViewModels, use cases, or repositories.
- Repository functions should return domain models, flows, or result wrappers instead of Firebase-specific objects.
- One-time UI events such as navigation or snackbars should use a separate event flow if needed.

Example state naming pattern:

```text
DashboardUiState
TransactionUiState
InvoiceUiState
```

Example event naming pattern:

```text
DashboardEvent
TransactionEvent
InvoiceEvent
```

## 9. Error, Loading, and Empty States

Every major screen should handle loading, empty data, Firebase/network errors, and validation errors.

### Loading

- Show a progress indicator when the screen is fetching data.
- Disable submit buttons while save operations are running.
- Use specific loading states such as `isLoading` and `isSaving` instead of one vague flag when the screen has both list loading and form submission.

### Empty Data

- `DashboardScreen`: Show zero-value summary cards and helpful empty insight cards.
- `TransactionListScreen`: Show an empty message when no income or expenses exist for the selected month.
- `GoalScreen`: Show the default MacBook Pro M4 goal setup if no active goal exists.
- `ReportsAnalyticsScreen`: Show an empty report state when no monthly summary or transaction data exists.
- `RecurringPaymentsScreen`: Show an empty state when no subscriptions or recurring payments are saved.
- `InvoiceScreen`: Show an empty state when no freelance invoices exist.

### Firebase or Network Error

- Show readable error messages without exposing raw stack traces.
- Allow retry where useful.
- Keep previously loaded data visible if a refresh fails.
- Handle permission errors as account/session issues.
- Handle unavailable network as a temporary connection problem.

### Validation Error

- Validate required fields before repository calls.
- Validate money fields: amount must be greater than zero, exchange rate must be greater than zero, and converted LKR amount must be valid.
- Validate supported currencies: only `LKR` and `USD`.
- Validate transaction type: only `INCOME` and `EXPENSE`.
- Validate invoice status: only `PAID`, `UNPAID`, and `OVERDUE`.
- Validate income source: salary, freelance, AdSense, crypto, investment, refund, or other.
- Show field-level errors where practical.
- Keep the user's entered form values after validation fails.
