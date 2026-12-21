package com.example.skilltreestcl

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.skilltreestcl.app.configureAppCheck
import com.example.skilltreestcl.auth.GoogleAuthHelper
import com.example.skilltreestcl.ui.screens.AuthScreen
import com.example.skilltreestcl.ui.screens.MainAppShell
import com.example.skilltreestcl.ui.theme.SkillTreeTheme
import com.example.skilltreestcl.viewmodel.StclViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

            val user = currentUser
            if (user == null) {
                SkillTreeTheme(darkTheme = false) {
                    AuthScreen(onAuthenticated = { signedInUser ->
                        currentUser = signedInUser
                    })
                }
            } else {
                key(user.uid) {
                    val vm: StclViewModel = viewModel(
                        key = user.uid,
                        factory = StclViewModel.factory(context, user),
                    )
                    val uiState by vm.uiState.collectAsStateWithLifecycle()
                    SkillTreeTheme(darkTheme = uiState.appState.settings.darkMode) {
                        MainAppShell(
                            viewModel = vm,
                            onSignOut = {
                                scope.launch {
                                    GoogleAuthHelper.signOut(context)
                                    currentUser = null
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
