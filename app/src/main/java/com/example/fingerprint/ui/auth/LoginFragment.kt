package com.example.fingerprint.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.fingerprint.R
import com.example.fingerprint.databinding.FragmentLoginBinding
import com.example.fingerprint.utils.AppPreference
import com.example.fingerprint.utils.StateManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val viewModel: LoginViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val pref = AppPreference.getInstance(requireContext())

        // Check if the user is already logged in
        if (pref.isLoggedIn()) {
            // If logged in, get the user data and show it on the screen
            val username = pref.getUserName() // Get username
            val email = pref.getEmail() // Get email

            // Show the user data (name and email) in the UI
      /*      binding.tvUserName.text = username
            binding.tvUserEmail.text = email
*/
            findNavController().navigate(R.id.fingerprintScanningFragment)
            return
        }

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString()
            val pass = binding.etPassword.text.toString()
            if (email.isNotEmpty() && pass.isNotEmpty()) {
                viewModel.login(email, pass)
            }
        }

        observeViewModel()
    }

    private fun observeViewModel() {
        viewModel.loginStatus.observe(viewLifecycleOwner) { state ->
            when (state) {
                is StateManager.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                }

                is StateManager.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val pref = AppPreference.getInstance(requireContext())
                    pref.saveUserData(
                        token = "dummy_uuid",
                        username = binding.etEmail.text.toString(),
                        email = binding.etEmail.text.toString()
                    )
                    // Get the saved user data
                    val username = binding.etEmail.text.toString()
                    val email = binding.etEmail.text.toString()

                  /*  // Show the user data (name and email) in the UI
                    binding.tvUserName.text = username
                    binding.tvUserEmail.text = email
*/
                    val bundle = Bundle().apply {
                        putString("user_role", state.role)
                    }
                    findNavController().navigate(R.id.fingerprintScanningFragment, bundle)

                }

                is StateManager.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(context, state.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}