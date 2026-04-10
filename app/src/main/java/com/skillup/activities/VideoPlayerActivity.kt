package com.skillup.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.Player
import com.skillup.databinding.ActivityVideoPlayerBinding
import com.skillup.utils.AIManager
import com.skillup.utils.Constants
import com.skillup.utils.SharedPrefHelper
import kotlinx.coroutines.launch

class VideoPlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVideoPlayerBinding
    private var player: ExoPlayer? = null
    private lateinit var sharedPrefHelper: SharedPrefHelper

    private var videoUrl: String = ""
    private var lessonTitle: String = ""
    private var lessonId: String = ""
    private var courseId: String = ""
    private var lessonDescription: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVideoPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPrefHelper = SharedPrefHelper.getInstance(this)

        getIntentData()
        setupToolbar()
        setupPlayer()
        setupListeners()
        checkLessonCompletionStatus()
    }

    private fun getIntentData() {
        videoUrl = intent.getStringExtra(Constants.EXTRA_VIDEO_URL) ?: ""
        lessonTitle = intent.getStringExtra(Constants.EXTRA_LESSON_TITLE) ?: "Video Lesson"
        lessonId = intent.getStringExtra(Constants.EXTRA_LESSON_ID) ?: ""
        courseId = intent.getStringExtra(Constants.EXTRA_COURSE_ID) ?: ""
        
        // In a real app, you'd pass the description too
        lessonDescription = "This lesson covers fundamental concepts of the topic."
        binding.tvVideoTitle.text = lessonTitle
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = lessonTitle

        binding.toolbar.setNavigationOnClickListener {
            onBackPressed()
        }
    }

    private fun setupPlayer() {
        if (videoUrl.isEmpty()) {
            videoUrl = "https://res.cloudinary.com/dbmb4nbhp/video/upload/v1774546304/Recording_2026-03-26_225446_v3merq.mp4"
        }

        player = ExoPlayer.Builder(this).build()
        binding.playerView.player = player

        val mediaItem = MediaItem.fromUri(android.net.Uri.parse(videoUrl))
        player?.setMediaItem(mediaItem)

        player?.prepare()
        player?.play()

        player?.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                when (state) {
                    Player.STATE_BUFFERING -> binding.progressBar.visibility = View.VISIBLE
                    Player.STATE_READY -> binding.progressBar.visibility = View.GONE
                    Player.STATE_ENDED -> {
                        if (binding.btnMarkComplete.visibility != View.GONE) {
                            binding.btnMarkComplete.visibility = View.VISIBLE
                        }
                    }
                }
            }
        })
    }

    private fun setupListeners() {
        binding.btnMarkComplete.setOnClickListener {
            completeLesson()
        }

        binding.btnSummarize.setOnClickListener {
            summarizeLesson()
        }
    }

    private fun checkLessonCompletionStatus() {
        val user = sharedPrefHelper.getUser()
        if (user?.completedLessons?.contains(lessonId) == true) {
            binding.btnMarkComplete.visibility = View.GONE
            Toast.makeText(this, "Lesson already completed!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun completeLesson() {
        if (courseId.isNotEmpty() && lessonId.isNotEmpty()) {
            sharedPrefHelper.markLessonComplete(courseId, lessonId)
            binding.btnMarkComplete.visibility = View.GONE
            Toast.makeText(this, "Lesson marked as complete!", Toast.LENGTH_SHORT).show()
            
            // Send result back to CourseDetailActivity to refresh UI
            setResult(RESULT_OK)
        }
    }

    private fun summarizeLesson() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            val summary = AIManager.summarizeVideo(lessonTitle, lessonDescription)
            binding.progressBar.visibility = View.GONE
            
            if (summary != null) {
                binding.cardSummary.visibility = View.VISIBLE
                binding.tvSummaryContent.text = summary
                binding.btnSummarize.visibility = View.GONE
            } else {
                Toast.makeText(this@VideoPlayerActivity, "Failed to generate summary", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        player?.release()
        player = null
    }
}