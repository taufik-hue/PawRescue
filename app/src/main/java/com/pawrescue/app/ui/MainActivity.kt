package com.pawrescue.app.ui

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.commit
import com.pawrescue.app.R
import com.pawrescue.app.databinding.ActivityMainBinding
import com.pawrescue.app.ui.adoption.*
import com.pawrescue.app.ui.auth.*
import com.pawrescue.app.ui.home.*
import com.pawrescue.app.ui.profile.*
import com.pawrescue.app.ui.report.*
import com.pawrescue.app.viewmodel.SessionViewModel

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    val session: SessionViewModel by viewModels()
    private var syncing = false
    private val tabBack =
        object : androidx.activity.OnBackPressedCallback(false) {
            override fun handleOnBackPressed() {
                landing()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars =
                insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.displayCutout() or
                        WindowInsetsCompat.Type.ime()
                )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        onBackPressedDispatcher.addCallback(this, tabBack)
        binding.nav.setOnItemSelectedListener {
            if (!syncing)
                when (it.itemId) {
                    R.id.nav_home -> landing()
                    R.id.nav_reports -> root(ReportList())
                    R.id.nav_create -> push(ReportForm())
                    R.id.nav_pets -> root(PetList())
                    R.id.nav_profile -> root(ProfileScreen())
                }
            true
        }
        supportFragmentManager.registerFragmentLifecycleCallbacks(
            object : FragmentManager.FragmentLifecycleCallbacks() {
                override fun onFragmentResumed(fm: FragmentManager, f: Fragment) {
                    updateNav(f)
                }
            },
            false,
        )
        if (
            savedInstanceState == null ||
                (session.profile == null &&
                    supportFragmentManager.findFragmentById(R.id.host) !is AuthScreen)
        )
            root(SplashScreen())
    }

    private fun updateNav(f: Fragment) {
        val selected =
            when (f) {
                is HomeScreen,
                is AdminScreen -> R.id.nav_home
                is ReportList ->
                    if (f.arguments?.getString("mode").isNullOrBlank()) R.id.nav_reports else 0
                is PetList -> R.id.nav_pets
                is ProfileScreen -> R.id.nav_profile
                else -> 0
            }
        tabBack.isEnabled =
            selected != 0 &&
                selected != R.id.nav_home &&
                supportFragmentManager.backStackEntryCount == 0
        syncing = true
        binding.nav.isVisible = selected != 0
        if (selected != 0) binding.nav.selectedItemId = selected
        syncing = false
    }

    fun landing() = root(if (session.profile?.role == "admin") AdminScreen() else HomeScreen())

    fun root(screen: Fragment) {
        supportFragmentManager.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.host, screen)
        }
    }

    fun push(screen: Fragment) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.host, screen)
            addToBackStack(null)
        }
    }

    fun back() = onBackPressedDispatcher.onBackPressed()
}
