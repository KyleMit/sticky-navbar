package io.github.kylemit.navbar

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.RippleDrawable
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.widget.ImageButton
import android.widget.ImageView
import kotlin.math.roundToInt

internal class NavbarStrip(context: Context, attrs: AttributeSet?) : ViewGroup(context, attrs) {
    private val actions = NavigationAction.entries
    private val buttons = actions.map { action ->
        ImageButton(context).apply {
            background = RippleDrawable(
                ColorStateList.valueOf(0x33ffffff),
                null,
                ColorDrawable(Color.WHITE),
            )
            setImageResource(action.icon)
            scaleType = ImageView.ScaleType.CENTER
            contentDescription = context.getString(action.label)
            isLongClickable = false
            filterTouchesWhenObscured = true
            addView(this)
        }
    }

    private var activeButton: ImageButton? = null

    init {
        setBackgroundResource(R.color.strip_tint)
        isMotionEventSplittingEnabled = false
        disarm()
    }

    fun arm(onClick: (NavigationAction) -> Unit) {
        buttons.zip(actions).forEach { (button, action) ->
            button.setOnClickListener { onClick(action) }
            button.isEnabled = true
        }
    }

    fun disarm() {
        cancelPendingInputEvents()
        activeButton = null
        buttons.forEach { button ->
            button.isPressed = false
            button.isEnabled = false
            button.setOnClickListener(null)
            button.isClickable = false
        }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            activeButton = buttons.firstOrNull { it.isEnabled && inside(it, event) }
        }
        val button = activeButton ?: return false
        if (event.actionMasked == MotionEvent.ACTION_CANCEL || event.pointerCount != 1 || !inside(button, event)) {
            val cancel = MotionEvent.obtain(event)
            cancel.action = MotionEvent.ACTION_CANCEL
            super.dispatchTouchEvent(cancel)
            cancel.recycle()
            activeButton = null
            return true
        }
        if (event.actionMasked == MotionEvent.ACTION_UP) activeButton = null
        return super.dispatchTouchEvent(event)
    }

    override fun onInitializeAccessibilityEvent(event: AccessibilityEvent) {
        super.onInitializeAccessibilityEvent(event)
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            event.className = NavbarStrip::class.java.name
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        buttons.forEachIndexed { index, button ->
            val left = boundary(index, width)
            val right = boundary(index + 1, width)
            val center = NavbarConfig.iconCenters[index] * width
            val padding = (2 * center - left - right).roundToInt()
            button.setPadding(padding.coerceAtLeast(0), 0, (-padding).coerceAtLeast(0), 0)
            button.measure(
                MeasureSpec.makeMeasureSpec(right - left, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
            )
        }
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val width = right - left
        buttons.forEachIndexed { index, button ->
            button.layout(boundary(index, width), 0, boundary(index + 1, width), bottom - top)
        }
    }

    private fun boundary(index: Int, width: Int): Int = when (index) {
        0 -> 0
        buttons.size -> width
        else -> ((NavbarConfig.iconCenters[index - 1] + NavbarConfig.iconCenters[index]) * width / 2).roundToInt()
    }

    private fun inside(button: ImageButton, event: MotionEvent): Boolean =
        event.x >= button.left && event.x < button.right && event.y >= 0 && event.y < height
}
