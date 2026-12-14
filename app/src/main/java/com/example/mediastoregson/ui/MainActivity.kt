package com.example.mediastoregson.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mediastoregson.R
import com.example.mediastoregson.data.User
import com.example.mediastoregson.data.UserRepository
import com.example.mediastoregson.databinding.ActivityMainBinding
import com.example.mediastoregson.viewmodel.UserViewModel
import com.example.mediastoregson.viewmodel.UserViewModelFactory
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var userViewModel: UserViewModel
    private lateinit var userAdapter: UserAdapter

    private var selectedUserId: String? = null

    private val exportLauncher =
        registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            uri?.let {
                userViewModel.exportToUri(it)
                Toast.makeText(
                    this,
                    "Data berhasil diekspor",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    private val importLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let {
                userViewModel.mergeImport(it)
                Toast.makeText(
                    this,
                    "Proses import selesai",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViewModel()
        setupRecyclerView()
        setupObservers()
        setupButtons()

        userViewModel.loadUsers()
    }

    private fun setupViewModel() {
        val repository = UserRepository(applicationContext)
        val factory = UserViewModelFactory(repository)

        userViewModel = ViewModelProvider(
            this,
            factory
        )[UserViewModel::class.java]
    }

    private fun setupRecyclerView() {
        userAdapter = UserAdapter(
            onEdit = { user ->
                editUser(user)
            },
            onDelete = { user ->
                deleteUser(user)
            }
        )

        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = userAdapter
        }
    }

    private fun setupObservers() {
        userViewModel.users.observe(this) { users ->
            userAdapter.submitList(users.toList())
        }
    }

    private fun setupButtons() {
        binding.btnAdd.setOnClickListener {
            saveUser()
        }

        binding.btnExport.setOnClickListener {
            exportLauncher.launch("user.json")
        }

        binding.btnImport.setOnClickListener {
            importLauncher.launch(arrayOf("application/json"))
        }
    }

    private fun saveUser() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()

        if (name.isEmpty() || email.isEmpty()) {
            Toast.makeText(
                this,
                "Nama dan email harus diisi",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val user = if (selectedUserId == null) {
            User(
                name = name,
                email = email
            )
        } else {
            User(
                id = selectedUserId!!,
                name = name,
                email = email
            )
        }

        userViewModel.addOrUpdate(user)
        clearForm()

        Toast.makeText(
            this,
            "Data berhasil disimpan",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun editUser(user: User) {
        selectedUserId = user.id

        binding.etId.setText(user.id)
        binding.etName.setText(user.name)
        binding.etEmail.setText(user.email)

        binding.btnAdd.text = getString(R.string.update)
    }

    private fun deleteUser(user: User) {
        userViewModel.deleteUser(user)

        Snackbar.make(
            binding.root,
            "Data berhasil dihapus",
            Snackbar.LENGTH_LONG
        ).setAction("UNDO") {
            userViewModel.undoDelete()
        }.show()
    }

    private fun clearForm() {
        selectedUserId = null

        binding.etId.text.clear()
        binding.etName.text.clear()
        binding.etEmail.text.clear()

        binding.btnAdd.text = getString(R.string.add)
    }
}
