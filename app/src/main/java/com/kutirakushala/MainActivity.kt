package com.kutirakushala

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.*
import androidx.navigation.compose.*
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.kutirakushala.ui.screens.auth.AuthScreen
import com.kutirakushala.ui.screens.auth.SplashScreen
import com.kutirakushala.ui.screens.buyer.BuyerDashboard
import com.kutirakushala.ui.screens.buyer.BusinessDetailScreen
import com.kutirakushala.ui.screens.seller.AddProductScreen
import com.kutirakushala.ui.screens.seller.SellerDashboard
import com.kutirakushala.ui.screens.seller.SetupProfileScreen
import com.kutirakushala.ui.screens.shared.ChatbotScreen
import com.kutirakushala.ui.screens.shared.ChatInboxScreen
import com.kutirakushala.ui.screens.shared.InAppChatScreen
import com.kutirakushala.ui.screens.shared.OrdersScreen
import com.kutirakushala.ui.theme.KutiraKushalaTheme
import com.kutirakushala.viewmodel.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object Routes {
    const val SPLASH  = "splash"
    const val AUTH    = "auth"
    const val CHATBOT = "chatbot"
}

fun String.enc(): String = java.net.URLEncoder.encode(this.ifBlank { "_" }, "UTF-8")
fun String.dec(): String = java.net.URLDecoder.decode(this, "UTF-8").let { if (it == "_") "" else it }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // ── Firebase App Check ──────────────────────────────────────────────
        // Run on IO thread — Play Integrity can block on emulators if called on main thread
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val appCheck = FirebaseAppCheck.getInstance()
                if (BuildConfig.DEBUG) {
                    appCheck.installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                } else {
                    appCheck.installAppCheckProviderFactory(
                        PlayIntegrityAppCheckProviderFactory.getInstance()
                    )
                }
            } catch (e: Exception) {
                // AppCheck failure is non-fatal — app continues without attestation
            }
        }

        // ── Suppress reCAPTCHA timeout noise on emulators ──────────────────
        if (BuildConfig.DEBUG) {
            try {
                FirebaseAuth.getInstance().firebaseAuthSettings
                    .setAppVerificationDisabledForTesting(true)
            } catch (e: Exception) { /* ignore */ }
        }

        val geminiKey = BuildConfig.OPENROUTER_API_KEY

        setContent {
            KutiraKushalaTheme {
                val nav         = rememberNavController()
                val authVM: AuthViewModel         = viewModel()
                val businessVM: BusinessViewModel = viewModel()
                val chatVM      = remember { ChatViewModel(geminiKey) }
                val inAppChatVM = remember { InAppChatViewModel(geminiKey) }
                val orderVM: OrderViewModel       = viewModel()

                NavHost(nav, startDestination = Routes.SPLASH) {

                    // Splash
                    composable(Routes.SPLASH) {
                        SplashScreen(authVM) {
                            when (val s = authVM.state.value) {
                                is AuthState.SuccessBuyer  ->
                                    nav.navigate("buyer_dash/${s.uid}/${s.name.enc()}/${s.location.enc()}") {
                                        popUpTo(Routes.SPLASH) { inclusive = true } }
                                is AuthState.SuccessSeller ->
                                    nav.navigate("seller_dash/${s.uid}/${s.name.enc()}") {
                                        popUpTo(Routes.SPLASH) { inclusive = true } }
                                else -> nav.navigate(Routes.AUTH) {
                                    popUpTo(Routes.SPLASH) { inclusive = true } }
                            }
                        }
                    }

                    // Auth
                    composable(Routes.AUTH) {
                        AuthScreen(
                            viewModel = authVM,
                            onBuyer   = { uid, name, location ->
                                nav.navigate("buyer_dash/$uid/${name.enc()}/${location.enc()}") {
                                    popUpTo(Routes.AUTH) { inclusive = true } }
                            },
                            onSeller  = { uid, name ->
                                nav.navigate("seller_dash/$uid/${name.enc()}") {
                                    popUpTo(Routes.AUTH) { inclusive = true } }
                            }
                        )
                    }

                    // Buyer dashboard
                    composable("buyer_dash/{uid}/{name}/{loc}",
                        arguments = listOf(
                            navArgument("uid")  { type = NavType.StringType },
                            navArgument("name") { type = NavType.StringType },
                            navArgument("loc")  { type = NavType.StringType }
                        )
                    ) { back ->
                        val uid  = back.arguments?.getString("uid") ?: ""
                        val name = back.arguments?.getString("name")?.dec() ?: ""
                        val loc  = back.arguments?.getString("loc")?.dec() ?: ""
                        BuyerDashboard(
                            buyerUid          = uid,
                            buyerName         = name,
                            authViewModel     = authVM,
                            businessViewModel = businessVM,
                            orderViewModel    = orderVM,
                            chatViewModel     = inAppChatVM,
                            onBusinessClick   = { bizId ->
                                nav.navigate("biz_detail/$bizId/$uid/${name.enc()}/${loc.enc()}")
                            },
                            onChatbot = { nav.navigate(Routes.CHATBOT) },
                            onInbox   = { nav.navigate("inbox/$uid/buyer") },
                            onOrders  = { nav.navigate("orders/$uid/buyer") },
                            onSignOut = { nav.navigate(Routes.AUTH) { popUpTo(0) { inclusive = true } } }
                        )
                    }

                    // Business detail
                    composable("biz_detail/{bizId}/{buyerUid}/{buyerName}/{buyerLoc}",
                        arguments = listOf(
                            navArgument("bizId")     { type = NavType.StringType },
                            navArgument("buyerUid")  { type = NavType.StringType },
                            navArgument("buyerName") { type = NavType.StringType },
                            navArgument("buyerLoc")  { type = NavType.StringType }
                        )
                    ) { back ->
                        val bizId = back.arguments?.getString("bizId") ?: ""
                        val bUid  = back.arguments?.getString("buyerUid") ?: ""
                        val bName = back.arguments?.getString("buyerName")?.dec() ?: ""
                        val bLoc  = back.arguments?.getString("buyerLoc")?.dec() ?: ""
                        BusinessDetailScreen(
                            businessId        = bizId,
                            buyerUid          = bUid,
                            buyerName         = bName,
                            buyerLocation     = bLoc,
                            businessViewModel = businessVM,
                            chatViewModel     = inAppChatVM,
                            orderViewModel    = orderVM,
                            authViewModel     = authVM,
                            onBack            = { nav.popBackStack() },
                            onOpenChat        = { threadId, sellerName, sellerUid ->
                                val biz = businessVM.myBusiness.value
                                nav.navigate(
                                    "chat/$threadId/$bUid/${bName.enc()}/buyer/" +
                                            "${sellerName.enc()}/$sellerUid/" +
                                            "${(biz?.businessName ?: "").enc()}/" +
                                            "${(biz?.skillArea ?: "").enc()}/" +
                                            "${biz?.capacityThisWeek ?: 0}/" +
                                            "${(biz?.capacityUnit ?: "").enc()}/0"
                                )
                            }
                        )
                    }

                    // Seller dashboard
                    composable("seller_dash/{uid}/{name}",
                        arguments = listOf(
                            navArgument("uid")  { type = NavType.StringType },
                            navArgument("name") { type = NavType.StringType }
                        )
                    ) { back ->
                        val uid  = back.arguments?.getString("uid") ?: ""
                        val name = back.arguments?.getString("name")?.dec() ?: ""
                        SellerDashboard(
                            uid               = uid,
                            sellerName        = name,
                            authViewModel     = authVM,
                            businessViewModel = businessVM,
                            orderViewModel    = orderVM,
                            chatViewModel     = inAppChatVM,
                            onAddProduct      = {
                                val cat = businessVM.myBusiness.value?.category ?: "Craft"
                                nav.navigate("add_product/$uid/$cat")
                            },
                            onChatbot      = { nav.navigate(Routes.CHATBOT) },
                            onInbox        = { nav.navigate("inbox/$uid/seller") },
                            onOrders       = { nav.navigate("orders/$uid/seller") },
                            onSetupProfile = { nav.navigate("setup/$uid/${name.enc()}/_") },
                            onSignOut      = { nav.navigate(Routes.AUTH) { popUpTo(0) { inclusive = true } } }
                        )
                    }

                    // Setup profile
                    composable("setup/{uid}/{ownerName}/{ownerPhone}",
                        arguments = listOf(
                            navArgument("uid")       { type = NavType.StringType },
                            navArgument("ownerName") { type = NavType.StringType },
                            navArgument("ownerPhone"){ type = NavType.StringType; defaultValue = "" }
                        )
                    ) { back ->
                        SetupProfileScreen(
                            uid        = back.arguments?.getString("uid") ?: "",
                            ownerName  = back.arguments?.getString("ownerName")?.dec() ?: "",
                            ownerPhone = back.arguments?.getString("ownerPhone") ?: "",
                            viewModel  = businessVM,
                            onDone     = { nav.popBackStack() }
                        )
                    }

                    // Add product
                    composable("add_product/{bizId}/{category}",
                        arguments = listOf(
                            navArgument("bizId")    { type = NavType.StringType },
                            navArgument("category") { type = NavType.StringType }
                        )
                    ) { back ->
                        AddProductScreen(
                            businessId        = back.arguments?.getString("bizId") ?: "",
                            category          = back.arguments?.getString("category") ?: "Craft",
                            businessViewModel = businessVM,
                            chatViewModel     = chatVM,
                            onBack            = { nav.popBackStack() }
                        )
                    }

                    // AI Chatbot
                    composable(Routes.CHATBOT) {
                        ChatbotScreen(chatVM) { nav.popBackStack() }
                    }

                    // Orders screen
                    composable("orders/{uid}/{role}",
                        arguments = listOf(
                            navArgument("uid")  { type = NavType.StringType },
                            navArgument("role") { type = NavType.StringType }
                        )
                    ) { back ->
                        val oUid  = back.arguments?.getString("uid") ?: ""
                        val oRole = back.arguments?.getString("role") ?: "buyer"
                        OrdersScreen(
                            currentUserUid  = oUid,
                            currentUserRole = oRole,
                            viewModel       = orderVM,
                            onBack          = { nav.popBackStack() },
                            onInbox         = { nav.navigate("inbox/$oUid/$oRole") },
                            onHome          = { nav.popBackStack() }
                        )
                    }

                    // Chat inbox
                    composable("inbox/{uid}/{role}",
                        arguments = listOf(
                            navArgument("uid")  { type = NavType.StringType },
                            navArgument("role") { type = NavType.StringType }
                        )
                    ) { back ->
                        val uid  = back.arguments?.getString("uid") ?: ""
                        val role = back.arguments?.getString("role") ?: "buyer"
                        ChatInboxScreen(
                            currentUserUid  = uid,
                            currentUserRole = role,
                            viewModel       = inAppChatVM,
                            onThreadClick   = { threadId, otherName, sellerUid, myName ->
                                val biz = businessVM.myBusiness.value
                                nav.navigate(
                                    "chat/$threadId/$uid/${myName.enc()}/$role/${otherName.enc()}/$sellerUid/" +
                                            "${(biz?.businessName ?: "").enc()}/" +
                                            "${(biz?.skillArea ?: "").enc()}/${biz?.capacityThisWeek ?: 0}/" +
                                            "${(biz?.capacityUnit ?: "").enc()}/0"
                                )
                            },
                            onBack   = { nav.popBackStack() },
                            onOrders = { nav.navigate("orders/$uid/$role") },
                            onHome   = { nav.popBackStack() }
                        )
                    }

                    // In-app chat
                    composable(
                        "chat/{threadId}/{myUid}/{myName}/{myRole}/{otherName}/{sellerUid}/{bizName}/{product}/{capacity}/{capUnit}/{price}",
                        arguments = listOf(
                            navArgument("threadId") { type = NavType.StringType },
                            navArgument("myUid")    { type = NavType.StringType },
                            navArgument("myName")   { type = NavType.StringType },
                            navArgument("myRole")   { type = NavType.StringType },
                            navArgument("otherName"){ type = NavType.StringType },
                            navArgument("sellerUid"){ type = NavType.StringType },
                            navArgument("bizName")  { type = NavType.StringType },
                            navArgument("product")  { type = NavType.StringType },
                            navArgument("capacity") { type = NavType.IntType; defaultValue = 0 },
                            navArgument("capUnit")  { type = NavType.StringType },
                            navArgument("price")    { type = NavType.IntType; defaultValue = 0 }
                        )
                    ) { back ->
                        val a = back.arguments!!
                        InAppChatScreen(
                            threadId        = a.getString("threadId") ?: "",
                            currentUserUid  = a.getString("myUid") ?: "",
                            currentUserName = a.getString("myName")?.dec() ?: "",
                            currentUserRole = a.getString("myRole") ?: "buyer",
                            otherPartyName  = a.getString("otherName")?.dec() ?: "",
                            sellerUid       = a.getString("sellerUid") ?: "",
                            sellerName      = a.getString("otherName")?.dec() ?: "",
                            businessName    = a.getString("bizName")?.dec() ?: "",
                            productName     = a.getString("product")?.dec() ?: "",
                            capacity        = a.getInt("capacity"),
                            capacityUnit    = a.getString("capUnit")?.dec() ?: "",
                            price           = a.getInt("price").toDouble(),
                            viewModel       = inAppChatVM,
                            orderViewModel  = orderVM,
                            businessViewModel = businessVM,
                            authViewModel   = authVM,
                            onBack          = { nav.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}