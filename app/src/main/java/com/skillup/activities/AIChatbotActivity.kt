package com.skillup.activities

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.skillup.adapters.ChatAdapter
import com.skillup.databinding.ActivityAiChatbotBinding
import com.skillup.models.ChatMessage
import com.skillup.utils.AIManager
import kotlinx.coroutines.launch

class AIChatbotActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiChatbotBinding
    private val messages = mutableListOf<ChatMessage>()
    private lateinit var adapter: ChatAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiChatbotBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupListeners()
        
        // Initial greeting
        addMessage("Hello! I am your SkillUp AI Tutor. How can I help you today?", false)
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressed() }
    }

    private fun setupRecyclerView() {
        adapter = ChatAdapter(messages)
        binding.recyclerViewChat.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewChat.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnSend.setOnClickListener {
            val userText = binding.etMessage.text.toString().trim()
            if (userText.isNotEmpty()) {
                sendMessage(userText)
            }
        }
    }

    private fun sendMessage(text: String) {
        addMessage(text, true)
        binding.etMessage.text.clear()
        
        binding.progressBar.visibility = View.VISIBLE
        
        lifecycleScope.launch {
            val response = AIManager.askAi(text)
            binding.progressBar.visibility = View.GONE
            
            if (response != null) {
                addMessage(response, false)
            } else {
                Toast.makeText(this@AIChatbotActivity, "Failed to get AI response", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun addMessage(text: String, isUser: Boolean) {
        messages.add(ChatMessage(text, isUser))
        adapter.notifyItemInserted(messages.size - 1)
        binding.recyclerViewChat.scrollToPosition(messages.size - 1)
    }
}