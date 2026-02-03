package com.samadul.ielts

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.samadul.ielts.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.cardListening.setOnClickListener {
            startActivity(Intent(this, ListeningActivity::class.java))
        }

        binding.cardReading.setOnClickListener {
            startActivity(Intent(this, ReadingActivity::class.java))
        }

        binding.cardWriting.setOnClickListener {
            startActivity(Intent(this, WritingActivity::class.java))
        }

        binding.cardSpeaking.setOnClickListener {
            startActivity(Intent(this, SpeakingActivity::class.java))
        }

        binding.cardBangladeshSightseeing.setOnClickListener {
            val intent = Intent(this, SightseeingListActivity::class.java)
            intent.putExtra(SightseeingListActivity.EXTRA_LIST_TYPE, SightseeingListType.BANGLADESH.name)
            startActivity(intent)
        }

        binding.cardWorldSightseeing.setOnClickListener {
            val intent = Intent(this, SightseeingListActivity::class.java)
            intent.putExtra(SightseeingListActivity.EXTRA_LIST_TYPE, SightseeingListType.WORLD.name)
            startActivity(intent)
        }
    }
}