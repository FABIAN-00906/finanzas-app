package com.fabianmarin.finanzas.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.fabianmarin.finanzas.FinanzasApp
import com.fabianmarin.finanzas.ui.accounts.AccountsViewModel
import com.fabianmarin.finanzas.ui.backup.BackupViewModel
import com.fabianmarin.finanzas.ui.budgets.BudgetsViewModel
import com.fabianmarin.finanzas.ui.categories.CategoriesViewModel
import com.fabianmarin.finanzas.ui.editor.TransactionEditorViewModel
import com.fabianmarin.finanzas.ui.goals.GoalsViewModel
import com.fabianmarin.finanzas.ui.home.HomeViewModel
import com.fabianmarin.finanzas.ui.payments.PaymentsViewModel
import com.fabianmarin.finanzas.ui.plan.PlanViewModel
import com.fabianmarin.finanzas.ui.quickadd.QuickAddViewModel
import com.fabianmarin.finanzas.ui.recap.RecapViewModel
import com.fabianmarin.finanzas.ui.recurring.RecurringViewModel
import com.fabianmarin.finanzas.ui.statistics.StatisticsViewModel
import com.fabianmarin.finanzas.ui.transactions.TransactionsViewModel

/** Fábrica única de ViewModels: inyecta los repositorios del [com.fabianmarin.finanzas.di.AppContainer]. */
object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val container = finanzasApp().container
            HomeViewModel(container.transactionRepository, container.userPreferencesRepository)
        }
        initializer {
            TransactionsViewModel(finanzasApp().container.transactionRepository)
        }
        initializer {
            val container = finanzasApp().container
            TransactionEditorViewModel(
                savedStateHandle = createSavedStateHandle(),
                transactionRepository = container.transactionRepository,
                categoryRepository = container.categoryRepository,
                accountRepository = container.accountRepository,
                undoManager = container.undoManager,
            )
        }
        initializer {
            val container = finanzasApp().container
            BudgetsViewModel(
                budgetRepository = container.budgetRepository,
                transactionRepository = container.transactionRepository,
                categoryRepository = container.categoryRepository,
            )
        }
        initializer {
            StatisticsViewModel(finanzasApp().container.transactionRepository)
        }
        initializer {
            val container = finanzasApp().container
            PlanViewModel(container.spendingPlanRepository, container.transactionRepository)
        }
        initializer {
            val container = finanzasApp().container
            QuickAddViewModel(container.categoryRepository, container.transactionRepository, container.accountRepository, container.undoManager)
        }
        initializer {
            val container = finanzasApp().container
            PaymentsViewModel(
                paymentRepository = container.scheduledPaymentRepository,
                accountRepository = container.accountRepository,
                categoryRepository = container.categoryRepository,
                undoManager = container.undoManager,
            )
        }
        initializer {
            AccountsViewModel(finanzasApp().container.accountRepository)
        }
        initializer {
            val container = finanzasApp().container
            RecurringViewModel(container.recurringTransactionRepository, container.categoryRepository, container.accountRepository)
        }
        initializer {
            val container = finanzasApp().container
            BackupViewModel(container.backupRepository, container.documentFiles)
        }
        initializer {
            GoalsViewModel(finanzasApp().container.savingsGoalRepository)
        }
        initializer {
            CategoriesViewModel(finanzasApp().container.categoryRepository)
        }
        initializer {
            RecapViewModel(createSavedStateHandle(), finanzasApp().container.transactionRepository)
        }
    }
}

private fun CreationExtras.finanzasApp(): FinanzasApp =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp
