package com.pawrescue.app

import android.os.SystemClock
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pawrescue.app.data.model.UserProfile
import com.pawrescue.app.data.repository.Accounts
import com.pawrescue.app.ui.MainActivity
import com.pawrescue.app.ui.adoption.PetDetail
import com.pawrescue.app.ui.args
import com.pawrescue.app.ui.auth.AuthScreen
import com.pawrescue.app.ui.home.AdminScreen
import com.pawrescue.app.ui.report.ReportDetail
import org.junit.Assert.*
import org.junit.Assume.assumeFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LaunchTest {
    private fun ActivityScenario<MainActivity>.awaitScreen(predicate: (MainActivity) -> Boolean) {
        val end = SystemClock.elapsedRealtime() + 45000
        do {
            var ready = false
            onActivity { ready = predicate(it) }
            if (ready) return
            SystemClock.sleep(100)
        } while (SystemClock.elapsedRealtime() < end)
        fail("Waktu tunggu tampilan habis")
    }

    private fun ActivityScenario<MainActivity>.tap(id: Int) = onActivity { a ->
        val button = a.findViewById<View>(id)
        assertNotNull(button)
        assertTrue(button.isEnabled)
        assertTrue(button.performClick())
        a.supportFragmentManager.executePendingTransactions()
    }

    @Test
    fun startRegisterRotateAndReturn() {
        ActivityScenario.launch(MainActivity::class.java).use { screen ->
            screen.awaitScreen {
                it.supportFragmentManager.findFragmentById(R.id.host) is AuthScreen
            }
            screen.tap(R.id.switch_mode)
            screen.onActivity { a -> a.findViewById<EditText>(R.id.name).setText("Budi Santoso") }
            screen.recreate()
            screen.onActivity { a ->
                assertEquals("Budi Santoso", a.findViewById<EditText>(R.id.name).text.toString())
            }
            screen.tap(R.id.switch_mode)
            screen.onActivity { a ->
                assertEquals(
                    a.getString(R.string.sign_in),
                    a.findViewById<TextView>(R.id.submit).text.toString(),
                )
            }
        }
    }

    @Test
    fun layoutsNavigationAndReportDraftSurviveRecreation() {
        ActivityScenario.launch(MainActivity::class.java).use { screen ->
            screen.awaitScreen {
                it.supportFragmentManager.findFragmentById(R.id.host) is AuthScreen
            }
            screen.onActivity { a ->
                // UI-only fixture for a build with no Firebase project. No backend writes or fake
                // sign-in.
                assumeFalse(Accounts.configured(a))
                a.session.session(UserProfile(uid = "ui-test", name = "DEMO Budi", role = "user"))
                a.landing()
                a.supportFragmentManager.executePendingTransactions()
            }
            screen.tap(R.id.hero)
            screen.onActivity { a ->
                a.findViewById<EditText>(R.id.description)
                    .setText("DEMO kucing ditemukan di kampus")
            }
            screen.recreate()
            screen.onActivity { a ->
                assertEquals(
                    "DEMO kucing ditemukan di kampus",
                    a.findViewById<EditText>(R.id.description).text.toString(),
                )
            }
            screen.tap(R.id.choose)
            screen.onActivity { a ->
                assertEquals(
                    a.getString(R.string.need_maps),
                    a.findViewById<TextView>(R.id.state).text.toString(),
                )
                a.back()
                a.supportFragmentManager.executePendingTransactions()
                a.back()
                a.supportFragmentManager.executePendingTransactions()
            }
            screen.tap(R.id.nav_reports)
            screen.tap(R.id.map)
            screen.onActivity { a ->
                a.back()
                a.supportFragmentManager.executePendingTransactions()
            }
            screen.tap(R.id.nav_pets)
            screen.onActivity { a ->
                a.push(PetDetail().args("id" to "ui-test"))
                a.supportFragmentManager.executePendingTransactions()
                assertNotNull(a.findViewById<View>(R.id.applicant))
                a.back()
                a.supportFragmentManager.executePendingTransactions()
            }
            screen.tap(R.id.nav_profile)
            screen.tap(R.id.settings)
            screen.onActivity { a ->
                assertEquals("DEMO Budi", a.findViewById<EditText>(R.id.name).text.toString())
                a.session.session(
                    UserProfile(uid = "ui-test-admin", name = "DEMO Relawan", role = "admin")
                )
                a.root(AdminScreen())
                a.supportFragmentManager.executePendingTransactions()
                assertNotNull(a.findViewById<View>(R.id.stats))
                a.push(ReportDetail().args("id" to "ui-test"))
                a.supportFragmentManager.executePendingTransactions()
                assertNotNull(a.findViewById<View>(R.id.timeline))
            }
        }
    }
}
