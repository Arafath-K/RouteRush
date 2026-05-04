package com.example.routerush

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

@Composable
fun RouteRushApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val api = NetworkClient.getApi(context)

    NavHost(navController = navController, startDestination = "login") {
        
        composable("login") {
            LoginScreen(
                api = api,
                onLoginSuccess = { navController.navigate("search") { popUpTo("login") { inclusive = true } } },
                onNavigateToRegister = { navController.navigate("register") }
            )
        }

        composable("register") {
            RegisterScreen(
                api = api,
                onRegisterSuccess = { navController.popBackStack() },
                onNavigateToLogin = { navController.popBackStack() }
            )
        }

        composable("search") {
            SearchScreen(
                api = api,
                onSearch = { from, to, date ->
                    navController.navigate("results/$from/$to/$date")
                }
            )
        }

        composable(
            "results/{from}/{to}/{date}",
            arguments = listOf(
                navArgument("from") { type = NavType.StringType },
                navArgument("to") { type = NavType.StringType },
                navArgument("date") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val from = backStackEntry.arguments?.getString("from") ?: ""
            val to = backStackEntry.arguments?.getString("to") ?: ""
            val date = backStackEntry.arguments?.getString("date") ?: ""

            BusListScreen(
                api = api,
                from = from,
                to = to,
                date = date,
                onBusSelected = { busId, price ->
                    navController.navigate("seats/$busId/$date/$price")
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            "seats/{busId}/{date}/{price}",
            arguments = listOf(
                navArgument("busId") { type = NavType.IntType },
                navArgument("date") { type = NavType.StringType },
                navArgument("price") { type = NavType.FloatType }
            )
        ) { backStackEntry ->
            val busId = backStackEntry.arguments?.getInt("busId") ?: 0
            val date = backStackEntry.arguments?.getString("date") ?: ""
            val price = backStackEntry.arguments?.getFloat("price") ?: 0f

            SeatSelectionScreen(
                api = api,
                busId = busId,
                date = date,
                price = price.toDouble(),
                onSeatsSelected = { selectedSeats ->
                    // For simplicity, passing selected seats as a comma-separated string
                    val seatsStr = selectedSeats.joinToString(",")
                    navController.navigate("payment/$seatsStr/$price")
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            "payment/{seats}/{price}",
            arguments = listOf(
                navArgument("seats") { type = NavType.StringType },
                navArgument("price") { type = NavType.FloatType }
            )
        ) { backStackEntry ->
            val seatsStr = backStackEntry.arguments?.getString("seats") ?: ""
            val price = backStackEntry.arguments?.getFloat("price")?.toDouble() ?: 0.0
            val selectedSeats = seatsStr.split(",")

            PaymentScreen(
                api = api,
                selectedSeats = selectedSeats,
                pricePerSeat = price,
                onPaymentSuccess = { bookingId ->
                    navController.navigate("ticket/$bookingId") {
                        popUpTo("search") { inclusive = false }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            "ticket/{bookingId}",
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
            TicketScreen(
                bookingId = bookingId,
                onBackToHome = {
                    navController.navigate("search") {
                        popUpTo("search") { inclusive = true }
                    }
                }
            )
        }
    }
}
