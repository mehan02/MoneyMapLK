# MoneyMap LK Firestore Schema

## Schema Overview

MoneyMap LK uses Firebase Authentication for identity and Cloud Firestore for user-specific finance data. Each authenticated user owns one root profile document under `users/{userId}`.  

Primary collection structure:

```text
users/{userId}
users/{userId}/transactions/{transactionId}
users/{userId}/goals/{goalId}
users/{userId}/recurringPayments/{paymentId}
users/{userId}/invoices/{invoiceId}
users/{userId}/categories/{categoryId}
users/{userId}/monthlySummaries/{monthId}
```

This structure keeps Kavindu Silva's salary, freelance income, Google AdSense income, crypto income, expenses, recurring payments, invoices, savings goal, dashboard summaries, and reports scoped to his authenticated Firebase user ID.

## Shared Field Conventions

### Supported Currencies

MoneyMap LK Version 1 supports:

- `LKR`
- `USD`

All reports and dashboard totals should use LKR as the base display currency.

### Multi-Currency Amount Structure

Any record that stores money should use:

```json
{
  "originalAmount": 250.00,
  "originalCurrency": "USD",
  "exchangeRateToLkr": 310.00,
  "convertedAmountLkr": 77500.00
}
```

For LKR records, `exchangeRateToLkr` should be `1.0`, and `convertedAmountLkr` should match `originalAmount`.

### Transaction Types

Allowed values:

- `INCOME`
- `EXPENSE`

### Income Sources

Allowed income source values:

- `SALARY`
- `FREELANCE`
- `ADSENSE`
- `CRYPTO`
- `INVESTMENT`
- `REFUND`
- `OTHER`

### Invoice Status

Allowed values:

- `PAID`
- `UNPAID`
- `OVERDUE`

### Spending Behavior Flags

Expense and recurring payment records should include:

```json
{
  "isCommitted": true,
  "isDiscretionary": false,
  "isRecurring": true
}
```

- `isCommitted`: Required or planned spending, such as subscriptions, rent, loan payments, or work tools.
- `isDiscretionary`: Flexible spending, such as eating out, shopping, entertainment, or optional purchases.
- `isRecurring`: Spending or income that repeats on a schedule.

Only one of `isCommitted` and `isDiscretionary` should normally be true for an expense.

## 1. users/{userId}

### Purpose

Stores the authenticated user's profile, app preferences, default currency, and financial setup values needed to personalize MoneyMap LK.

### Fields

| Field | Type | Required | Description |
| --- | --- | --- | --- |
| `uid` | string | yes | Firebase Authentication user ID. |
| `displayName` | string | yes | User's display name. |
| `email` | string | yes | User's email from Firebase Authentication. |
| `city` | string | no | User's city, such as Colombo. |
| `occupation` | string | no | User's role, such as junior software engineer. |
| `defaultCurrency` | string | yes | Main reporting currency. Version 1 default is `LKR`. |
| `supportedCurrencies` | array<string> | yes | Supported currencies, usually `["LKR", "USD"]`. |
| `monthlySalaryLkr` | number | no | Optional salary baseline in LKR. |
| `plannedSavingsAllocationLkr` | number | no | Amount reserved for savings calculations. |
| `safeToSpendBufferLkr` | number | no | Optional emergency buffer excluded from spending. |
| `financialMonthStartDay` | number | yes | Day of month used for monthly summaries. |
| `createdAt` | timestamp | yes | Profile creation timestamp. |
| `updatedAt` | timestamp | yes | Last profile update timestamp. |

### Example Document

Path:

```text
users/kavinduUserId
```

```json
{
  "uid": "kavinduUserId",
  "displayName": "Kavindu Silva",
  "email": "kavindu@example.com",
  "city": "Colombo",
  "occupation": "Junior Software Engineer",
  "defaultCurrency": "LKR",
  "supportedCurrencies": ["LKR", "USD"],
  "monthlySalaryLkr": 180000.00,
  "plannedSavingsAllocationLkr": 50000.00,
  "safeToSpendBufferLkr": 15000.00,
  "financialMonthStartDay": 1,
  "createdAt": "2026-05-19T10:30:00Z",
  "updatedAt": "2026-05-19T10:30:00Z"
}
```

### Why This Collection Exists

The user document connects Firebase Authentication to MoneyMap LK's finance data. It stores profile and setup values once instead of duplicating them across every transaction, invoice, or goal.

### How It Supports Kavindu's Scenario

Kavindu's profile stores his Colombo-based personal setup, default LKR reporting currency, USD support for AdSense, and planned savings allocation for the MacBook Pro M4 goal. These values help calculate the dashboard and Safe-to-Spend amount.

### Required Firestore Indexes

No custom composite index is required for direct reads by document ID.

Optional single-field indexes can remain enabled for:

- `email`
- `createdAt`

### Security Rule Idea

Only the authenticated owner should read or write the document:

```text
allow read, write: if request.auth != null
  && request.auth.uid == userId;
```

Profile writes should validate that `uid == request.auth.uid`, `defaultCurrency in ["LKR", "USD"]`, and `supportedCurrencies` only contains supported values.

## 2. users/{userId}/transactions/{transactionId}

### Purpose

Stores both income and expense records. This collection powers transaction history, dashboard totals, Safe-to-Spend calculations, category reports, income source reports, and monthly summaries.

### Fields

| Field | Type | Required | Description |
| --- | --- | --- | --- |
| `transactionId` | string | yes | Firestore document ID copied into the document for easier mapping. |
| `userId` | string | yes | Owner user ID. |
| `type` | string | yes | `INCOME` or `EXPENSE`. |
| `title` | string | yes | Short transaction name. |
| `category` | string | yes | Expense or income category. |
| `incomeSource` | string | required for income | `SALARY`, `FREELANCE`, `ADSENSE`, `CRYPTO`, `INVESTMENT`, `REFUND`, or `OTHER`. |
| `originalAmount` | number | yes | Amount in the original currency. |
| `originalCurrency` | string | yes | `LKR` or `USD`. |
| `exchangeRateToLkr` | number | yes | Exchange rate used when saving the transaction. |
| `convertedAmountLkr` | number | yes | LKR value used for reports and dashboard totals. |
| `transactionDate` | timestamp | yes | Date the income or expense happened. |
| `monthId` | string | yes | Month key in `YYYY-MM` format, such as `2026-05`. |
| `paymentMethod` | string | no | Cash, bank, card, wallet, crypto wallet, etc. |
| `note` | string | no | Optional description. |
| `isCommitted` | boolean | yes | True for required or planned spending. |
| `isDiscretionary` | boolean | yes | True for flexible spending. |
| `isRecurring` | boolean | yes | True when generated from or linked to a recurring payment. |
| `recurringPaymentId` | string | no | Related recurring payment ID. |
| `invoiceId` | string | no | Related invoice ID when freelance income is paid. |
| `createdAt` | timestamp | yes | Record creation timestamp. |
| `updatedAt` | timestamp | yes | Last update timestamp. |

### Example Document

Path:

```text
users/kavinduUserId/transactions/txnAdsenseMay2026
```

```json
{
  "transactionId": "txnAdsenseMay2026",
  "userId": "kavinduUserId",
  "type": "INCOME",
  "title": "Google AdSense May Payout",
  "category": "Online income",
  "incomeSource": "ADSENSE",
  "originalAmount": 250.00,
  "originalCurrency": "USD",
  "exchangeRateToLkr": 310.00,
  "convertedAmountLkr": 77500.00,
  "transactionDate": "2026-05-19T00:00:00Z",
  "monthId": "2026-05",
  "paymentMethod": "Bank transfer",
  "note": "AdSense revenue received in USD",
  "isCommitted": false,
  "isDiscretionary": false,
  "isRecurring": false,
  "createdAt": "2026-05-19T11:00:00Z",
  "updatedAt": "2026-05-19T11:00:00Z"
}
```

Expense example:

```json
{
  "transactionId": "txnNetflixMay2026",
  "userId": "kavinduUserId",
  "type": "EXPENSE",
  "title": "Netflix Subscription",
  "category": "Subscriptions",
  "originalAmount": 3990.00,
  "originalCurrency": "LKR",
  "exchangeRateToLkr": 1.00,
  "convertedAmountLkr": 3990.00,
  "transactionDate": "2026-05-15T00:00:00Z",
  "monthId": "2026-05",
  "paymentMethod": "Debit card",
  "note": "Monthly entertainment subscription",
  "isCommitted": true,
  "isDiscretionary": false,
  "isRecurring": true,
  "recurringPaymentId": "recNetflix",
  "createdAt": "2026-05-15T08:00:00Z",
  "updatedAt": "2026-05-15T08:00:00Z"
}
```

### Why This Collection Exists

Income and expenses share common reporting needs: amount, currency, date, month, category, and notes. Keeping them in one `transactions` collection makes dashboard and report queries simpler while still separating records by `type`.

### How It Supports Kavindu's Scenario

Kavindu can record salary, freelance income, AdSense USD income, crypto income, refunds, and investments in the same flow. He can also track expenses and mark them as discretionary or committed, helping MoneyMap LK explain why his available spending balance changed.

### Required Firestore Indexes

Recommended composite indexes:

| Query | Fields |
| --- | --- |
| Monthly transaction list | `monthId ASC`, `transactionDate DESC` |
| Income by month | `type ASC`, `monthId ASC`, `transactionDate DESC` |
| Expense by month | `type ASC`, `monthId ASC`, `transactionDate DESC` |
| Income source reports | `type ASC`, `incomeSource ASC`, `monthId ASC` |
| Category reports | `type ASC`, `category ASC`, `monthId ASC` |
| Committed spending report | `type ASC`, `isCommitted ASC`, `monthId ASC` |
| Discretionary spending report | `type ASC`, `isDiscretionary ASC`, `monthId ASC` |
| Recurring transaction lookup | `isRecurring ASC`, `monthId ASC`, `transactionDate DESC` |

### Security Rule Idea

Only the authenticated owner should access transaction documents:

```text
allow read, write: if request.auth != null
  && request.auth.uid == userId;
```

Validation should require:

- `type in ["INCOME", "EXPENSE"]`
- `originalCurrency in ["LKR", "USD"]`
- `originalAmount > 0`
- `exchangeRateToLkr > 0`
- `convertedAmountLkr > 0`
- Income records must use a valid `incomeSource`
- Expense records should include `isCommitted`, `isDiscretionary`, and `isRecurring`

## 3. users/{userId}/goals/{goalId}

### Purpose

Stores savings goals. Version 1 uses this for Kavindu's MacBook Pro M4 goal worth LKR 490,000.

### Fields

| Field | Type | Required | Description |
| --- | --- | --- | --- |
| `goalId` | string | yes | Firestore document ID copied into the document. |
| `userId` | string | yes | Owner user ID. |
| `name` | string | yes | Goal name. |
| `description` | string | no | Goal description. |
| `targetAmountLkr` | number | yes | Target amount in LKR. |
| `savedAmountLkr` | number | yes | Current saved amount. |
| `remainingAmountLkr` | number | yes | Remaining amount to reach the target. |
| `progressPercentage` | number | yes | Saved progress from 0 to 100. |
| `targetDate` | timestamp | no | Optional planned completion date. |
| `priority` | string | no | Example values: `LOW`, `MEDIUM`, `HIGH`. |
| `isActive` | boolean | yes | Whether the goal is active. |
| `createdAt` | timestamp | yes | Record creation timestamp. |
| `updatedAt` | timestamp | yes | Last update timestamp. |

### Example Document

Path:

```text
users/kavinduUserId/goals/macbookProM4
```

```json
{
  "goalId": "macbookProM4",
  "userId": "kavinduUserId",
  "name": "MacBook Pro M4",
  "description": "Savings goal for a MacBook Pro M4 worth LKR 490,000",
  "targetAmountLkr": 490000.00,
  "savedAmountLkr": 125000.00,
  "remainingAmountLkr": 365000.00,
  "progressPercentage": 25.51,
  "targetDate": "2026-12-31T00:00:00Z",
  "priority": "HIGH",
  "isActive": true,
  "createdAt": "2026-05-19T11:10:00Z",
  "updatedAt": "2026-05-19T11:10:00Z"
}
```

### Why This Collection Exists

Savings goals are not normal transactions. They represent planned future outcomes and need their own progress fields for dashboard cards and motivational tracking.

### How It Supports Kavindu's Scenario

Kavindu can immediately see whether he is moving toward the MacBook Pro M4 target. The dashboard can show saved amount, remaining amount, and progress percentage without recalculating the goal from every transaction on each screen load.

### Required Firestore Indexes

Recommended composite indexes:

| Query | Fields |
| --- | --- |
| Active goals | `isActive ASC`, `createdAt DESC` |
| Goal priority list | `isActive ASC`, `priority ASC`, `createdAt DESC` |

### Security Rule Idea

Only the authenticated owner should access goal documents:

```text
allow read, write: if request.auth != null
  && request.auth.uid == userId;
```

Validation should require:

- `targetAmountLkr > 0`
- `savedAmountLkr >= 0`
- `savedAmountLkr <= targetAmountLkr`
- `remainingAmountLkr >= 0`
- `progressPercentage >= 0 && progressPercentage <= 100`

## 4. users/{userId}/recurringPayments/{paymentId}

### Purpose

Stores subscriptions and recurring payments that affect future cash flow and Safe-to-Spend calculations.

### Fields

| Field | Type | Required | Description |
| --- | --- | --- | --- |
| `paymentId` | string | yes | Firestore document ID copied into the document. |
| `userId` | string | yes | Owner user ID. |
| `title` | string | yes | Payment name. |
| `category` | string | yes | Payment category. |
| `originalAmount` | number | yes | Amount in original currency. |
| `originalCurrency` | string | yes | `LKR` or `USD`. |
| `exchangeRateToLkr` | number | yes | Exchange rate used for planning. |
| `convertedAmountLkr` | number | yes | LKR value used for dashboard and reports. |
| `frequency` | string | yes | Example values: `WEEKLY`, `MONTHLY`, `YEARLY`. |
| `nextDueDate` | timestamp | yes | Next payment date. |
| `lastPaidDate` | timestamp | no | Last paid date. |
| `paymentMethod` | string | no | Card, bank, cash, etc. |
| `isActive` | boolean | yes | Whether the recurring payment is active. |
| `isCommitted` | boolean | yes | Usually true for required subscriptions or tools. |
| `isDiscretionary` | boolean | yes | True for optional recurring spending. |
| `isRecurring` | boolean | yes | Always true for this collection. |
| `autoCreateTransaction` | boolean | no | Whether the app should create an expense when marked paid. |
| `note` | string | no | Optional note. |
| `createdAt` | timestamp | yes | Record creation timestamp. |
| `updatedAt` | timestamp | yes | Last update timestamp. |

### Example Document

Path:

```text
users/kavinduUserId/recurringPayments/recGoogleCloud
```

```json
{
  "paymentId": "recGoogleCloud",
  "userId": "kavinduUserId",
  "title": "Google Cloud Tools",
  "category": "Work tools",
  "originalAmount": 12.00,
  "originalCurrency": "USD",
  "exchangeRateToLkr": 310.00,
  "convertedAmountLkr": 3720.00,
  "frequency": "MONTHLY",
  "nextDueDate": "2026-06-05T00:00:00Z",
  "lastPaidDate": "2026-05-05T00:00:00Z",
  "paymentMethod": "Debit card",
  "isActive": true,
  "isCommitted": true,
  "isDiscretionary": false,
  "isRecurring": true,
  "autoCreateTransaction": true,
  "note": "Cloud tools used for freelance projects",
  "createdAt": "2026-05-19T11:20:00Z",
  "updatedAt": "2026-05-19T11:20:00Z"
}
```

### Why This Collection Exists

Recurring payments are future obligations. They need to be tracked even before an expense transaction exists so the dashboard can warn Kavindu and calculate a more realistic Safe-to-Spend amount.

### How It Supports Kavindu's Scenario

Kavindu may forget subscriptions, mobile packages, software tools, and cloud services. This collection allows MoneyMap LK to show upcoming committed costs before they reduce his balance.

### Required Firestore Indexes

Recommended composite indexes:

| Query | Fields |
| --- | --- |
| Upcoming active payments | `isActive ASC`, `nextDueDate ASC` |
| Committed upcoming payments | `isActive ASC`, `isCommitted ASC`, `nextDueDate ASC` |
| Discretionary recurring payments | `isActive ASC`, `isDiscretionary ASC`, `nextDueDate ASC` |
| Category reports | `category ASC`, `isActive ASC`, `nextDueDate ASC` |

### Security Rule Idea

Only the authenticated owner should access recurring payment documents:

```text
allow read, write: if request.auth != null
  && request.auth.uid == userId;
```

Validation should require:

- `originalCurrency in ["LKR", "USD"]`
- `originalAmount > 0`
- `exchangeRateToLkr > 0`
- `convertedAmountLkr > 0`
- `frequency in ["WEEKLY", "MONTHLY", "YEARLY"]`
- `isRecurring == true`

## 5. users/{userId}/invoices/{invoiceId}

### Purpose

Stores freelance invoice records and payment status. This collection supports invoice tracking, overdue follow-ups, freelance income planning, and dashboard insight cards.

### Fields

| Field | Type | Required | Description |
| --- | --- | --- | --- |
| `invoiceId` | string | yes | Firestore document ID copied into the document. |
| `userId` | string | yes | Owner user ID. |
| `clientName` | string | yes | Freelance client name. |
| `projectName` | string | yes | Project or work title. |
| `invoiceNumber` | string | no | User-defined invoice number. |
| `status` | string | yes | `PAID`, `UNPAID`, or `OVERDUE`. |
| `originalAmount` | number | yes | Invoice amount in original currency. |
| `originalCurrency` | string | yes | `LKR` or `USD`. |
| `exchangeRateToLkr` | number | yes | Exchange rate used for planning. |
| `convertedAmountLkr` | number | yes | LKR value used in summaries. |
| `issuedDate` | timestamp | yes | Invoice issue date. |
| `dueDate` | timestamp | yes | Payment due date. |
| `paidDate` | timestamp | no | Actual paid date. |
| `followUpDate` | timestamp | no | Planned follow-up date. |
| `followUpNote` | string | no | Reminder or contact note. |
| `linkedTransactionId` | string | no | Income transaction created after payment. |
| `createdAt` | timestamp | yes | Record creation timestamp. |
| `updatedAt` | timestamp | yes | Last update timestamp. |

### Example Document

Path:

```text
users/kavinduUserId/invoices/invPortfolioSite
```

```json
{
  "invoiceId": "invPortfolioSite",
  "userId": "kavinduUserId",
  "clientName": "ABC Digital",
  "projectName": "Portfolio Website",
  "invoiceNumber": "INV-2026-005",
  "status": "UNPAID",
  "originalAmount": 650.00,
  "originalCurrency": "USD",
  "exchangeRateToLkr": 310.00,
  "convertedAmountLkr": 201500.00,
  "issuedDate": "2026-05-10T00:00:00Z",
  "dueDate": "2026-05-25T00:00:00Z",
  "followUpDate": "2026-05-24T00:00:00Z",
  "followUpNote": "Message client one day before due date",
  "createdAt": "2026-05-19T11:30:00Z",
  "updatedAt": "2026-05-19T11:30:00Z"
}
```

Paid invoice example:

```json
{
  "invoiceId": "invMobileFixes",
  "userId": "kavinduUserId",
  "clientName": "Local Startup",
  "projectName": "Android Bug Fixes",
  "invoiceNumber": "INV-2026-004",
  "status": "PAID",
  "originalAmount": 75000.00,
  "originalCurrency": "LKR",
  "exchangeRateToLkr": 1.00,
  "convertedAmountLkr": 75000.00,
  "issuedDate": "2026-05-01T00:00:00Z",
  "dueDate": "2026-05-12T00:00:00Z",
  "paidDate": "2026-05-12T00:00:00Z",
  "linkedTransactionId": "txnFreelanceMobileFixes",
  "followUpNote": "Paid on time",
  "createdAt": "2026-05-01T09:00:00Z",
  "updatedAt": "2026-05-12T14:00:00Z"
}
```

### Why This Collection Exists

Freelance invoices have a lifecycle before they become income. They need due dates, statuses, and follow-up notes that do not belong in a normal transaction record.

### How It Supports Kavindu's Scenario

Kavindu struggles with forgotten freelance invoice follow-ups. This collection lets MoneyMap LK show unpaid and overdue invoices on the dashboard, helping him follow up before cash flow becomes a problem.

### Required Firestore Indexes

Recommended composite indexes:

| Query | Fields |
| --- | --- |
| Invoice status list | `status ASC`, `dueDate ASC` |
| Overdue invoice dashboard | `status ASC`, `dueDate ASC`, `convertedAmountLkr DESC` |
| Client invoice history | `clientName ASC`, `issuedDate DESC` |
| Follow-up reminders | `status ASC`, `followUpDate ASC` |

### Security Rule Idea

Only the authenticated owner should access invoice documents:

```text
allow read, write: if request.auth != null
  && request.auth.uid == userId;
```

Validation should require:

- `status in ["PAID", "UNPAID", "OVERDUE"]`
- `originalCurrency in ["LKR", "USD"]`
- `originalAmount > 0`
- `exchangeRateToLkr > 0`
- `convertedAmountLkr > 0`
- `dueDate >= issuedDate`
- `paidDate` should exist when `status == "PAID"`

## 6. users/{userId}/monthlySummaries/{monthId}

### Purpose

Stores pre-calculated monthly dashboard, report, and analytics values. The document ID should use `YYYY-MM`, such as `2026-05`.

### Fields

| Field | Type | Required | Description |
| --- | --- | --- | --- |
| `monthId` | string | yes | Month key in `YYYY-MM` format. |
| `userId` | string | yes | Owner user ID. |
| `totalIncomeLkr` | number | yes | Total converted income for the month. |
| `totalExpenseLkr` | number | yes | Total converted expenses for the month. |
| `balanceChangeLkr` | number | yes | Income minus expenses. |
| `committedSpendingLkr` | number | yes | Total committed expenses. |
| `discretionarySpendingLkr` | number | yes | Total discretionary expenses. |
| `recurringSpendingLkr` | number | yes | Total recurring expenses paid in the month. |
| `upcomingRecurringPaymentsLkr` | number | yes | Active upcoming recurring payments. |
| `plannedSavingsAllocationLkr` | number | yes | Savings reserved for the month. |
| `safeToSpendLkr` | number | yes | Dashboard Safe-to-Spend result. |
| `incomeBySource` | map<string, number> | yes | Income totals by source. |
| `expenseByCategory` | map<string, number> | yes | Expense totals by category. |
| `pendingInvoiceCount` | number | yes | Number of unpaid invoices. |
| `overdueInvoiceCount` | number | yes | Number of overdue invoices. |
| `pendingInvoiceAmountLkr` | number | yes | Total unpaid invoice amount. |
| `overdueInvoiceAmountLkr` | number | yes | Total overdue invoice amount. |
| `goalSavedAmountLkr` | number | no | MacBook goal saved amount at summary time. |
| `goalProgressPercentage` | number | no | MacBook goal progress at summary time. |
| `insights` | array<map> | no | Generated smart insight cards for the month. |
| `lastCalculatedAt` | timestamp | yes | Last calculation timestamp. |
| `createdAt` | timestamp | yes | Record creation timestamp. |
| `updatedAt` | timestamp | yes | Last update timestamp. |

### Example Document

Path:

```text
users/kavinduUserId/monthlySummaries/2026-05
```

```json
{
  "monthId": "2026-05",
  "userId": "kavinduUserId",
  "totalIncomeLkr": 382500.00,
  "totalExpenseLkr": 146250.00,
  "balanceChangeLkr": 236250.00,
  "committedSpendingLkr": 64250.00,
  "discretionarySpendingLkr": 82000.00,
  "recurringSpendingLkr": 18450.00,
  "upcomingRecurringPaymentsLkr": 22500.00,
  "plannedSavingsAllocationLkr": 50000.00,
  "safeToSpendLkr": 163750.00,
  "incomeBySource": {
    "SALARY": 180000.00,
    "FREELANCE": 125000.00,
    "ADSENSE": 77500.00,
    "CRYPTO": 0.00,
    "INVESTMENT": 0.00,
    "REFUND": 0.00,
    "OTHER": 0.00
  },
  "expenseByCategory": {
    "Food": 42000.00,
    "Transport": 18000.00,
    "Subscriptions": 18450.00,
    "Work tools": 3720.00,
    "Shopping": 29000.00,
    "Other": 35080.00
  },
  "pendingInvoiceCount": 2,
  "overdueInvoiceCount": 1,
  "pendingInvoiceAmountLkr": 201500.00,
  "overdueInvoiceAmountLkr": 85000.00,
  "goalSavedAmountLkr": 125000.00,
  "goalProgressPercentage": 25.51,
  "insights": [
    {
      "type": "OVERDUE_INVOICE",
      "title": "One invoice needs follow-up",
      "message": "You have LKR 85,000 overdue from freelance work.",
      "severity": "HIGH"
    },
    {
      "type": "SAFE_TO_SPEND",
      "title": "Safe-to-Spend updated",
      "message": "After upcoming payments and savings, you can safely spend LKR 163,750.",
      "severity": "INFO"
    }
  ],
  "lastCalculatedAt": "2026-05-19T12:00:00Z",
  "createdAt": "2026-05-19T12:00:00Z",
  "updatedAt": "2026-05-19T12:00:00Z"
}
```

### Why This Collection Exists

Dashboard and report screens need fast reads. Instead of recalculating totals from all transactions, invoices, goals, and recurring payments every time the dashboard opens, the app can read one monthly summary document.

### How It Supports Kavindu's Scenario

Kavindu needs quick visibility. The monthly summary supports real-time dashboard cards for income, expenses, Safe-to-Spend, invoice risk, subscriptions, and MacBook savings progress.

### Required Firestore Indexes

Recommended composite indexes:

| Query | Fields |
| --- | --- |
| Recent reports | `monthId DESC` |
| Summary recalculation audit | `lastCalculatedAt DESC` |

Because `monthId` is the document ID, direct reads like `monthlySummaries/2026-05` do not require a composite index.

### Security Rule Idea

Only the authenticated owner should access monthly summary documents:

```text
allow read, write: if request.auth != null
  && request.auth.uid == userId;
```

For stronger production security, client writes to summaries could be restricted. Version 1 may allow owner writes for assignment simplicity, but a better design is:

- Clients can read summaries.
- Clients can update source records such as transactions, goals, invoices, and recurring payments.
- A trusted backend or Cloud Function recalculates summary documents.

## 7. users/{userId}/categories/{categoryId}

### Purpose

Stores user-owned quick category definitions if the app is extended beyond the built-in category templates. Version 1 uses domain-defined category options for transaction and recurring payment entry, while historical transaction reports continue to group by the saved category text on each transaction.

### Fields

| Field | Type | Required | Description |
| --- | --- | --- | --- |
| `categoryId` | string | yes | Firestore document ID copied into the document. |
| `userId` | string | yes | Owner user ID. |
| `name` | string | yes | Category display name. |
| `type` | string | yes | `INCOME` or `EXPENSE`. |
| `sortOrder` | number | no | Optional display ordering value. |
| `isActive` | boolean | yes | Whether the category should be shown for new entries. |
| `createdAt` | timestamp | yes | Record creation timestamp. |
| `updatedAt` | timestamp | yes | Last update timestamp. |

### Required Firestore Indexes

Recommended composite indexes if user-managed quick categories are enabled:

| Query | Fields |
| --- | --- |
| Active category picker | `type ASC`, `isActive ASC`, `sortOrder ASC` |

### Security Rule Idea

Only the authenticated owner should access category documents. Deleting or deactivating a quick category should not delete older transactions because each transaction stores its own category text.

## Dashboard Real-Time Summary Strategy

MoneyMap LK can support real-time dashboard updates in two ways:

1. Listen directly to current-month `transactions`, active `recurringPayments`, active `goals`, and unpaid or overdue `invoices`.
2. Listen to `monthlySummaries/{currentMonthId}` for faster dashboard loading.

For Version 1, the recommended assignment-friendly approach is:

- Use real-time listeners on the current month transactions.
- Recalculate dashboard values in the ViewModel or repository.
- Store the result in `monthlySummaries/{monthId}`.
- Use `monthlySummaries` for reports and dashboard reloads.

Safe-to-Spend formula for Version 1:

```text
safeToSpendLkr = currentBalanceLkr
  - upcomingRecurringPaymentsLkr
  - plannedSavingsAllocationLkr
  - safeToSpendBufferLkr
```

## Reports and Analytics Support

The schema supports the following reports:

- Monthly income vs expense report from `monthlySummaries`.
- Income by source report from `transactions.incomeSource` and `monthlySummaries.incomeBySource`.
- Expense by category report from `transactions.category` and `monthlySummaries.expenseByCategory`.
- Committed vs discretionary spending report from `transactions.isCommitted` and `transactions.isDiscretionary`.
- Recurring payment report from `recurringPayments` and `transactions.isRecurring`.
- Invoice status report from `invoices.status`.
- MacBook savings progress report from `goals`.

## Firestore Security Rules Planning

All user-owned finance data should be scoped by Firebase Authentication UID.

Rule direction:

```text
match /users/{userId} {
  allow read, write: if request.auth != null
    && request.auth.uid == userId;

  match /{subcollection}/{documentId} {
    allow read, write: if request.auth != null
      && request.auth.uid == userId;
  }
}
```

Version 1 validation should also check:

- Authenticated user can only access their own `users/{userId}` path.
- Money values must be positive where required.
- Supported currencies are only `LKR` and `USD`.
- Transaction type is only `INCOME` or `EXPENSE`.
- Invoice status is only `PAID`, `UNPAID`, or `OVERDUE`.
- Income source is one of the approved MoneyMap LK source values.
- Timestamps should be valid Firestore timestamps.
- Created records should include `createdAt` and `updatedAt`.

 
 