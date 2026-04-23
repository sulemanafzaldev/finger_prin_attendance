package com.example.fingerprint.bottom

import android.content.Context
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.fingerprint.R
import com.example.fingerprint.databinding.ActivityHomeBinding
import com.example.fingerprint.utils.LocaleHelper
import com.google.android.material.bottomnavigation.BottomNavigationView
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeActivity : AppCompatActivity() {

    private lateinit var navController: NavController
    private var _binding: ActivityHomeBinding? = null
    private val binding get() = _binding!!

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
     //   enableEdgeToEdge()
        _binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.fragmentContainerView) as NavHostFragment
        navController = navHostFragment.navController

        val bottomNavigationView = binding.bottomNavigationView
        bottomNavigationView.setupWithNavController(navController)
//        checkUserRoleAndSetupMenu()

        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.allUsersFragment,
                R.id.fingerprintScanningFragment,
                R.id.settingsFragment -> bottomNavigationView.show()

                else -> bottomNavigationView.hide()
            }
        }
    }

    private fun checkUserRoleAndSetupMenu() {
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) return

        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        db.collection("Users").document(uid).get()
            .addOnSuccessListener { document ->
                val role = document.getString("role") ?: "employee"

                if (role != "admin") {
                    // ✅ Agar Employee hai to "Users" aur "Settings" menu se remove kar dein
                    // Note: R.id.allUsersFragment aur R.id.settingsFragment aapke menu XML wali IDs honi chahiye
                    binding.bottomNavigationView.menu.findItem(R.id.allUsersFragment)?.isVisible =
                        false
                    binding.bottomNavigationView.menu.findItem(R.id.settingsFragment)?.isVisible =
                        false
                }
            }
    }

    private fun BottomNavigationView.show() {
        this.visibility = android.view.View.VISIBLE
    }

    private fun BottomNavigationView.hide() {
        this.visibility = android.view.View.GONE
    }

}