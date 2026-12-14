package com.tgdownloader.app.ui

import android.content.Context
import android.content.res.ColorStateList
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.ImageView
import android.widget.SeekBar
import com.shuyu.gsyvideoplayer.video.StandardGSYVideoPlayer
import com.shuyu.gsyvideoplayer.utils.GSYVideoType
import com.tgdownloader.app.R
import kotlin.math.abs

/** GSY component with an original skin and explicit, non-overlapping gesture policy. */
internal class ModernGSYPlayer(context: Context) : StandardGSYVideoPlayer(context) {
    var onFailure: (() -> Unit)? = null
    var onSpeed: (() -> Unit)? = null
    var onOptions: (() -> Unit)? = null
    var onClose: (() -> Unit)? = null
    var onRotate: (() -> Unit)? = null
    var onFit: (() -> Unit)? = null
    private var sliderCanceled = false
    var foregroundAllowed = true
    var locked = false
        private set
    var chosenSpeed = 1f
        private set
    private var boosting = false
    private var dragging = false
    private var verticalGesture = false
    private var consumedGesture = false
    private var originPosition = 0L
    private var dragTarget = 0L
    private var startX = 0f
    private var startY = 0f
    private val feedbackView get() = findViewById<TextView>(R.id.player_feedback)
    private val clearFeedback = Runnable { if (!boosting && !dragging) feedbackView.visibility = GONE }
    private val gestures = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true
        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            if (locked) findViewById<View>(R.id.player_unlock).visibility = VISIBLE
            else if (!consumedGesture) onClickUiToggle(e)
            return true
        }
        override fun onDoubleTap(e: MotionEvent): Boolean {
            consumedGesture = true
            if (locked || !foregroundAllowed) return true
            when (playerTapZone(e.x, width.toFloat())) {
                -1 -> jump(-10_000)
                1 -> jump(10_000)
                else -> { clickStartIcon(); feedback(if (currentState == CURRENT_STATE_PLAYING) "播放" else "暂停") }
            }
            return true
        }
        override fun onLongPress(e: MotionEvent) {
            if (!locked && !consumedGesture && !dragging && !verticalGesture && currentState == CURRENT_STATE_PLAYING && foregroundAllowed) {
                consumedGesture = true
                boosting = true
                setSpeedPlaying(maxOf(2f, chosenSpeed), true)
                hideAllWidget()
                removeCallbacks(clearFeedback)
                feedbackView.visibility = GONE
                findViewById<TextView>(R.id.player_boost).apply {
                    text = context.getString(R.string.player_boost, maxOf(2f, chosenSpeed).toString().removeSuffix(".0"))
                    visibility = VISIBLE
                }
                performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                cancelDismissControlViewTimer()
            }
        }
    })
    override fun getLayoutId() = R.layout.player_modern
    init {
        setNeedShowWifiTip(false)
        setShowPauseCover(false)
        setReleaseWhenLossAudio(false)
        setDismissControlTime(3_500)
        setHideKey(false)
        mProgressBar.max = 10000
        mBackButton.setOnClickListener { onClose?.invoke() }
        mFullscreenButton.setOnClickListener { finishGesture(false); onRotate?.invoke() }
        findViewById<View>(R.id.player_speed).setOnClickListener { finishGesture(false); onSpeed?.invoke() }
        findViewById<View>(R.id.player_more).setOnClickListener { finishGesture(false); onOptions?.invoke() }
        findViewById<View>(R.id.player_lock).setOnClickListener { setLocked(true) }
        findViewById<View>(R.id.player_unlock).setOnClickListener { setLocked(false) }
        findViewById<View>(R.id.player_replay).setOnClickListener { jump(-10_000) }
        findViewById<View>(R.id.player_forward).setOnClickListener { jump(10_000) }
        findViewById<View>(R.id.player_fit).setOnClickListener { finishGesture(false); onFit?.invoke() }
    }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        findViewById<View>(R.id.player_fit).visibility = if (w / resources.displayMetrics.density < 350) GONE else VISIBLE
    }
    override fun updateStartImage() {
        (mStartButton as? ImageView)?.setImageResource(if (mCurrentState == CURRENT_STATE_PLAYING) R.drawable.player_pause else R.drawable.player_play)
    }
    fun updateFullscreen(active: Boolean) {
        mFullscreenButton.setImageResource(if (active) R.drawable.player_fullscreen_exit else R.drawable.player_fullscreen)
        mFullscreenButton.contentDescription = context.getString(if (active) R.string.player_exit_fullscreen else R.string.player_rotate)
    }
    override fun setProgressAndTime(progress: Long, secProgress: Long, currentTime: Long, totalTime: Long, forceChange: Boolean) {
        super.setProgressAndTime(progress, secProgress, currentTime, totalTime, forceChange)
        if (!mHadSeekTouch && !mTouchingProgressBar) {
            mProgressBar.progress = if (totalTime > 0) (currentTime.toDouble() / totalTime * mProgressBar.max).toInt().coerceIn(0, mProgressBar.max) else 0
            mProgressBar.secondaryProgress = (secProgress.coerceIn(0, 100) * mProgressBar.max / 100).toInt()
            mCurrentTimeTextView.text = playerTime(currentTime)
        }
    }
    override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
        if (fromUser) mCurrentTimeTextView.text = playerTime(playerSliderPosition(progress, seekBar.max, duration))
    }
    override fun onStartTrackingTouch(seekBar: SeekBar) { sliderCanceled = false; super.onStartTrackingTouch(seekBar) }
    override fun onStopTrackingTouch(seekBar: SeekBar) {
        if (!sliderCanceled && mHadPlay && foregroundAllowed && duration > 0) {
            val target = playerSliderPosition(seekBar.progress, seekBar.max, duration)
            mCurrentPosition = target
            gsyVideoManager.seekTo(target)
            refreshSubtitleAfterSeek(target)
        }
        mHadSeekTouch = false
    }
    fun applyAccent(color: Int) {
        val tint = ColorStateList.valueOf(color)
        mProgressBar.progressTintList = tint
        mProgressBar.thumbTintList = tint
        mBottomProgressBar.progressTintList = tint
        (mLoadingProgressBar as? ProgressBar)?.indeterminateTintList = tint
    }
    fun chooseSpeed(value: Float) {
        finishGesture(false)
        chosenSpeed = value
        setSpeedPlaying(value, true)
        findViewById<TextView>(R.id.player_speed).text = context.getString(R.string.player_speed_value, value.toString().removeSuffix(".0"))
    }
    fun setLocked(value: Boolean) {
        finishGesture(false)
        locked = value
        findViewById<View>(R.id.player_unlock).visibility = if (value) VISIBLE else GONE
        if (value) hideAllWidget() else { changeUiToPlayingShow(); startDismissControlViewTimer() }
    }
    fun setFill(fill: Boolean) {
        GSYVideoType.setShowType(if (fill) GSYVideoType.SCREEN_TYPE_FULL else GSYVideoType.SCREEN_TYPE_DEFAULT)
        mTextureView?.requestLayout()
    }
    fun setMuted(muted: Boolean) { com.shuyu.gsyvideoplayer.GSYVideoManager.instance().setNeedMute(muted) }
    override fun onPrepared() {
        setStartAfterPrepared(foregroundAllowed)
        super.onPrepared()
        if (!foregroundAllowed) onVideoPause()
    }
    override fun onVideoPause() { finishGesture(false); super.onVideoPause(); keepScreenOn = false }
    override fun onError(what: Int, extra: Int) { finishGesture(false); super.onError(what, extra); onFailure?.invoke() }
    override fun setViewShowState(view: View?, visibility: Int) {
        super.setViewShowState(view, if (locked && (view === mTopContainer || view === mBottomContainer || view === mStartButton)) INVISIBLE else visibility)
    }
    override fun onTouch(v: View, e: MotionEvent): Boolean {
        if (v.id == com.shuyu.gsyvideoplayer.R.id.progress && e.actionMasked == MotionEvent.ACTION_CANCEL) sliderCanceled = true
        if (v.id != com.shuyu.gsyvideoplayer.R.id.surface_container) return super.onTouch(v, e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                consumedGesture = false; dragging = false; verticalGesture = false
                startX = e.x; startY = e.y
                originPosition = currentPositionWhenPlaying.coerceAtLeast(0)
            }
            MotionEvent.ACTION_MOVE -> if (!locked && !boosting && !consumedGesture && foregroundAllowed) {
                val dx = e.x - startX; val dy = e.y - startY
                val slop = ViewConfiguration.get(context).scaledTouchSlop
                if (!dragging && !verticalGesture && maxOf(abs(dx), abs(dy)) > slop) {
                    if (abs(dx) > abs(dy) && duration > 0 && mHadPlay) {
                        dragging = true; cancelDismissControlViewTimer()
                        parent?.requestDisallowInterceptTouchEvent(true)
                    } else verticalGesture = true
                }
                if (dragging) {
                    dragTarget = playerDragPosition(originPosition, dx, width.toFloat(), duration)
                    val delta = (dragTarget - originPosition) / 1000
                    feedback("${playerTime(dragTarget)} / ${playerTime(duration)}\n${if (delta >= 0) "+" else ""}${delta}s · 松手跳转", true)
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> { consumedGesture = true; finishGesture(false) }
        }
        gestures.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_UP -> finishGesture(true)
            MotionEvent.ACTION_CANCEL -> { consumedGesture = true; finishGesture(false) }
        }
        return true
    }
    private fun jump(delta: Long) {
        if (!mHadPlay || duration <= 0) return
        gsyVideoManager.seekTo(playerSeekPosition(currentPositionWhenPlaying, delta, duration))
        feedback(if (delta < 0) "后退 10 秒" else "快进 10 秒")
        startDismissControlViewTimer()
    }
    fun finishGesture(commit: Boolean) {
        val wasGesture = boosting || dragging
        if (boosting) {
            boosting = false; setSpeedPlaying(chosenSpeed, true)
            findViewById<View>(R.id.player_boost).visibility = GONE
        }
        if (dragging) {
            if (commit && foregroundAllowed) gsyVideoManager.seekTo(dragTarget)
            dragging = false; consumedGesture = true
        }
        parent?.requestDisallowInterceptTouchEvent(false)
        if (wasGesture) { removeCallbacks(clearFeedback); feedbackView.visibility = GONE }
        startDismissControlViewTimer()
    }
    private fun feedback(text: String, persistent: Boolean = false) {
        removeCallbacks(clearFeedback)
        feedbackView.text = text; feedbackView.visibility = VISIBLE
        if (!persistent) postDelayed(clearFeedback, 900)
    }
    fun disposePlayer() {
        finishGesture(false); removeCallbacks(clearFeedback)
        cancelDismissControlViewTimer(); cancelProgressTimer()
        release(); keepScreenOn = false
    }
}
