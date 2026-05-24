package com.example.moneymaplk.core.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.moneymaplk.presentation.auth.AuthViewModel
import com.example.moneymaplk.presentation.auth.LoginScreen
import com.example.moneymaplk.presentation.auth.RegisterScreen
import com.example.moneymaplk.presentation.auth.SplashScreen
import com.example.moneymaplk.presentation.dashboard.DashboardScreen
import com.example.moneymaplk.presentation.dashboard.DashboardViewModel
import com.example.moneymaplk.presentation.goals.GoalScreen
import com.example.moneymaplk.presentation.goals.GoalViewModel
import com.example.moneymaplk.presentation.invoices.InvoiceScreen
import com.example.moneymaplk.presentation.invoices.InvoiceViewModel
import com.example.moneymaplk.presentation.profile.ProfileScreen
import com.example.moneymaplk.presentation.profile.ProfileViewModel
import com.example.moneymaplk.presentation.recurring.RecurringPaymentsScreen
import com.example.moneymaplk.presentation.recurring.RecurringPaymentViewModel
import com.example.moneymaplk.presentation.reports.ReportsAnalyticsScreen
import com.example.moneymaplk.presentation.reports.ReportsViewModel
import com.example.moneymaplk.presentation.setup.FinancialSetupScreen
import com.example.moneymaplk.presentation.setup.SetupViewModel
import com.example.moneymaplk.presentation.transaction.AddTransactionScreen
import com.example.moneymaplk.presentation.transaction.TransactionListScreen
import com.example.moneymaplk.presentation.transaction.TransactionViewModel

@Composable
fun MoneyMapNavGraph(
    navController: NavHostController = rememberNavController()
) {
    val authViewModel: AuthViewModel = viewModel()
    val setupViewModel: SetupViewModel = viewModel()
    val dashboardViewModel: DashboardViewModel = viewModel()
    val transactionViewModel: TransactionViewModel = viewModel()
    val goalViewModel: GoalViewModel = viewModel()
    val reportsViewModel: ReportsViewModel = viewModel()
    val recurringPaymentViewModel: RecurringPaymentViewModel = viewModel()
    val invoiceViewModel: InvoiceViewModel = viewModel()
    val profileViewModel: ProfileViewModel = viewModel()
    fun resetUserScopedState() {
        setupViewModel.resetSessionState()
        dashboardViewModel.resetSessionState()
        transactionViewModel.resetSessionState()
        goalViewModel.resetSessionState()
        reportsViewModel.resetSessionState()
        recurringPaymentViewModel.resetSessionState()
        invoiceViewModel.resetSessionState()
        profileViewModel.resetSessionState()
    }
    fun navigateToLoginClearingUserState() {
        resetUserScopedState()
        navController.navigate(AppRoute.Login.route) {
            popUpTo(0)
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = mainDestinations.any { destination ->
        currentDestination?.hierarchy?.any { it.route == destination.route.route } == true
    }
    val shouldNavigateHomeOnBack = mainDestinations
        .filterNot { destination -> destination.route == AppRoute.Dashboard }
        .any { destination ->
            currentDestination?.hierarchy?.any { it.route == destination.route.route } == true
        }

    BackHandler(enabled = shouldNavigateHomeOnBack) {
        navController.navigateToMainDestination(AppRoute.Dashboard)
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                MoneyMapBottomNavigation(navController = navController)
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.Splash.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppRoute.Splash.route) {
                SplashScreen(
                    authViewModel = authViewModel,
                    onNavigateToLogin = {
                        navController.navigate(AppRoute.Login.route) {
                            popUpTo(AppRoute.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToSetup = {
                        resetUserScopedState()
                        navController.navigate(AppRoute.FinancialSetup.route) {
                            popUpTo(AppRoute.Splash.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToDashboard = {
                        resetUserScopedState()
                        navController.navigate(AppRoute.Dashboard.route) {
                            popUpTo(AppRoute.Splash.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(AppRoute.Login.route) {
                LoginScreen(
                    authViewModel = authViewModel,
                    onNavigateToSetup = {
                        resetUserScopedState()
                        navController.navigate(AppRoute.FinancialSetup.route) {
                            popUpTo(AppRoute.Login.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToDashboard = {
                        resetUserScopedState()
                        navController.navigate(AppRoute.Dashboard.route) {
                            popUpTo(AppRoute.Login.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToRegister = {
                        navController.navigate(AppRoute.Register.route)
                    }
                )
            }
            composable(AppRoute.Register.route) {
                RegisterScreen(
                    authViewModel = authViewModel,
                    onRegisterSuccess = {
                        resetUserScopedState()
                        navController.navigate(AppRoute.FinancialSetup.route) {
                            popUpTo(AppRoute.Login.route) { inclusive = true }
                        }
                    },
                    onNavigateToDashboard = {
                        resetUserScopedState()
                        navController.navigate(AppRoute.Dashboard.route) {
                            popUpTo(AppRoute.Login.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToLogin = {
                        navController.popBackStack()
                    }
                )
            }
            composable(AppRoute.FinancialSetup.route) {
                FinancialSetupScreen(
                    setupViewModel = setupViewModel,
                    onSetupComplete = {
                        resetUserScopedState()
                        navController.navigate(AppRoute.Dashboard.route) {
                            popUpTo(AppRoute.FinancialSetup.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onRequireLogin = {
                        navigateToLoginClearingUserState()
                    }
                )
            }
            composable(AppRoute.Dashboard.route) {
                DashboardScreen(
                    dashboardViewModel = dashboardViewModel,
                    onAddTransactionClick = {
                        navController.navigate(AppRoute.AddTransaction.route)
                    },
                    onViewAllTransactionsClick = {
                        navController.navigateToMainDestination(AppRoute.Transactions)
                    },
                    onCreateGoalClick = {
                        navController.navigateToMainDestination(AppRoute.Goals)
                    },
                    onRecurringPaymentsClick = {
                        navController.navigate(AppRoute.RecurringPayments.route)
                    },
                    onInvoicesClick = {
                        navController.navigate(AppRoute.Invoices.route)
                    },
                    onRequireLogin = {
                        navigateToLoginClearingUserState()
                    }
                )
            }
            composable(AppRoute.AddTransaction.route) {
                AddTransactionScreen(
                    transactionViewModel = transactionViewModel,
                    onSaved = {
                        navController.navigate(AppRoute.Dashboard.route) {
                            popUpTo(AppRoute.Dashboard.route) { inclusive = true }
                        }
                    },
                    onBackClick = { navController.popBackStack() },
                    onRequireLogin = {
                        navigateToLoginClearingUserState()
                    }
                )
            }
            composable(AppRoute.Transactions.route) {
                TransactionListScreen(
                    transactionViewModel = transactionViewModel,
                    onAddTransaction = { navController.navigate(AppRoute.AddTransaction.route) },
                    onRequireLogin = {
                        navigateToLoginClearingUserState()
                    }
                )
            }
            composable(AppRoute.Goals.route) {
                GoalScreen(
                    goalViewModel = goalViewModel,
                    onRequireLogin = {
                        navigateToLoginClearingUserState()
                    }
                )
            }
            composable(AppRoute.Reports.route) {
                ReportsAnalyticsScreen(
                    reportsViewModel = reportsViewModel,
                    onRequireLogin = {
                        navigateToLoginClearingUserState()
                    }
                )
            }
            composable(AppRoute.RecurringPayments.route) {
                RecurringPaymentsScreen(
                    recurringPaymentViewModel = recurringPaymentViewModel,
                    onBackClick = { navController.popBackStack() },
                    onRequireLogin = {
                        navigateToLoginClearingUserState()
                    }
                )
            }
            composable(AppRoute.Invoices.route) {
                InvoiceScreen(
                    invoiceViewModel = invoiceViewModel,
                    onBackClick = { navController.popBackStack() },
                    onRequireLogin = {
                        navigateToLoginClearingUserState()
                    }
                )
            }
            composable(AppRoute.Profile.route) {
                ProfileScreen(
                    profileViewModel = profileViewModel,
                    onLogoutComplete = {
                        navigateToLoginClearingUserState()
                    }
                )
            }
        }
    }
}

@Composable
private fun MoneyMapBottomNavigation(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar {
        mainDestinations.forEach { destination ->
            val selected = currentDestination?.hierarchy?.any {
                it.route == destination.route.route
            } == true

            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigateToMainDestination(destination.route)
                },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = destination.label
                    )
                },
                label = {
                    Text(
                        text = destination.label,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            )
        }
    }
}

private fun NavHostController.navigateToMainDestination(route: AppRoute) {
    navigate(route.route) {
        popUpTo(AppRoute.Dashboard.route) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
