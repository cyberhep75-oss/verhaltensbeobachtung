package org.example.verhaltensbeobachtung

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible

class TimerActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_timer)

        if (BehaviorTimerService.startTimestamp == 0L) {
            BehaviorTimerService.startTimestamp = System.currentTimeMillis()
        }

        findViewById<TextView>(R.id.stop_btn).setOnClickListener {
            val duration =
                ((System.currentTimeMillis() - BehaviorTimerService.startTimestamp) / 1000).toInt()
            stopService(Intent(this, BehaviorTimerService::class.java))
            startActivity(Intent(this, FormActivity::class.java).apply {
                putExtra(FormActivity.EXTRA_START_TS, BehaviorTimerService.startTimestamp)
                putExtra(FormActivity.EXTRA_DURATION, duration)
            })
            finish()
        }

        tick()
    }

    private fun tick() {
        if (isFinishing || isDestroyed) return
        val secs =
            ((System.currentTimeMillis() - BehaviorTimerService.startTimestamp) / 1000).toInt()
        findViewById<TextView>(R.id.timer_tv).text = Utils.fmtDuration(secs)
        findViewById<TextView>(R.id.warning_tv).isVisible = secs >= 1800
        handler.postDelayed({ tick() }, 500)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
