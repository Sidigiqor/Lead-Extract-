package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.LeadRepository
import com.example.ui.LeadExtractScreen
import com.example.ui.LeadViewModel
import com.example.ui.LeadViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Create Database and Repository constructors
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = LeadRepository(database.leadDao)
        val viewModelFactory = LeadViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, viewModelFactory)[LeadViewModel::class.java]

        setContent {
            MyApplicationTheme {
                LeadExtractScreen(viewModel = viewModel)
            }
        }
    }
}
