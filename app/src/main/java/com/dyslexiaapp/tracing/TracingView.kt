package com.dyslexiaapp.tracing

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import com.dyslexiaapp.models.TracingPath
import android.text.TextPaint

/**
 * Custom View for finger tracing letters, numbers, and words
 * Provides real-time visual feedback and accuracy detection
 */
class TracingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // Paints (kept but guides hidden by default)
    private val guidePaint = Paint().apply {
        color = android.graphics.Color.parseColor("#FF9800")
        strokeWidth = 16f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        isAntiAlias = true
        pathEffect = DashPathEffect(floatArrayOf(24f, 20f), 0f)
    }
    private val userPathPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#2196F3")
        strokeWidth = 25f // Increased thickness
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        isAntiAlias = true
    }
    private val successPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#4CAF50")
        strokeWidth = 20f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        isAntiAlias = true
    }
    private val directionPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#FFB74D")
        strokeWidth = 8f
        style = Paint.Style.FILL_AND_STROKE
        isAntiAlias = true
    }

    private val textPathPaint = TextPaint().apply {
        color = android.graphics.Color.TRANSPARENT // Not for drawing, just for path generation
        textSize = 200f // Matches the font size in TracingActivity.kt Text composable
        typeface = Typeface.DEFAULT_BOLD // Matches font weight in TracingActivity.kt
        isAntiAlias = true
    }

    private val targetPath = Path()
    private val userPath = Path()

    private var tracingPath: TracingPath? = null
    private var transformedPoints: List<PointF> = emptyList()
    private var isTracing = false
    private var tracingProgress = 0f
    private var lastTouchPoint = PointF()
    private var isCompleted = false

    private var completionThreshold: Float = 0.9f // Increased for full drawing completion
    private var extraToleranceMarginPx: Float = 30f // Restricted drawing area

    private val padding = 120f // Defined as class member

    // Zoom (pinch only)
    private var scaleDetector: ScaleGestureDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            scaleFactor *= detector.scaleFactor
            scaleFactor = scaleFactor.coerceIn(1.0f, 3.0f)
            invalidate()
            return true
        }
    })
    private var scaleFactor: Float = 1.0f

    // Render flags
    private var showGuides: Boolean = false
    private var showUserStroke: Boolean = true // Re-enable user stroke

    // Character to be used for path generation, not for drawing in this view
    private var characterToDraw: String = ""

    private var onTracingProgress: ((Float) -> Unit)? = null
    private var onTracingComplete: (() -> Unit)? = null
    private var onTracingError: ((String) -> Unit)? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildTransformedGeometry()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val pivotX = width / 2f
        val pivotY = height / 2f
        canvas.save()
        canvas.scale(scaleFactor, scaleFactor, pivotX, pivotY)

        if (showGuides && !isCompleted) {
            canvas.drawPath(targetPath, guidePaint)
            drawDirectionCues(canvas)
        }

        if (showUserStroke) {
            canvas.drawPath(userPath, userPathPaint)
        }

        if (isCompleted && showGuides) {
            canvas.drawPath(targetPath, successPaint)
        }

        canvas.restore()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        // Always let the scale detector inspect events first
        scaleDetector.onTouchEvent(event)

        // If we're in the middle of a pinch, consume events
        val isScaling = scaleDetector.isInProgress || event.pointerCount > 1
        val mapped = mapTouchToCanvas(event.x, event.y)
        val x = mapped.x
        val y = mapped.y

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (!isScaling) startTracing(x, y)
                parent.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isScaling && isTracing) continueTracing(x, y)
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP -> {
                // consume to keep pinch working smoothly
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isTracing) stopTracing()
                parent.requestDisallowInterceptTouchEvent(false)
                return true
            }
            else -> return true
        }
    }

    private fun startTracing(x: Float, y: Float) {
        val pts = transformedPoints
        if (pts.isNotEmpty()) {
            val startPoint = pts.first()
            val tol = (tracingPath?.toleranceRadius ?: 60f) + extraToleranceMarginPx
            if (isWithinTolerance(x, y, startPoint.x, startPoint.y, tol)) {
                isTracing = true
                userPath.reset()
                userPath.moveTo(x, y)
                lastTouchPoint = PointF(x, y)
                tracingProgress = 0f
                invalidate()
            } else {
                onTracingError?.invoke("Start on the figure and trace its shape")
            }
        }
    }

    private fun continueTracing(x: Float, y: Float) {
        if (!isTracing) return
        val pts = transformedPoints
        if (pts.isEmpty()) return
        val nearestPoint = findNearestPointOnPath(x, y, pts)
        if (nearestPoint != null) {
            val distance = calculateDistance(x, y, nearestPoint.x, nearestPoint.y)
            val tol = (tracingPath?.toleranceRadius ?: 60f) + extraToleranceMarginPx
            if (distance <= tol) {
                userPath.lineTo(x, y)
                lastTouchPoint = PointF(x, y)
                val totalPathLength = calculatePathLength(pts)
                val currentProgress = calculateProgressAlongPath(pts, nearestPoint)
                tracingProgress = if (totalPathLength > 0f) (currentProgress / totalPathLength).coerceIn(0f, 1f) else 1f
                onTracingProgress?.invoke(tracingProgress)
                invalidate()
                if (tracingProgress >= completionThreshold) completeTracing()
            } else {
                onTracingError?.invoke("Stay within the figure outline")
            }
        }
    }

    private fun stopTracing() { isTracing = false }

    private fun completeTracing() {
        isTracing = false
        isCompleted = true
        onTracingComplete?.invoke()
        invalidate()
    }

    private fun drawDirectionCues(canvas: Canvas) {
        // This method is now implicitly disabled as showGuides is false
        // Re-enable showGuides if dotted cues are desired later
    }

    private fun isWithinTolerance(x1: Float, y1: Float, x2: Float, y2: Float, tolerance: Float): Boolean {
        return calculateDistance(x1, y1, x2, y2) <= tolerance
    }

    private fun findNearestPointOnPath(x: Float, y: Float, points: List<PointF>): PointF? {
        var nearestPoint: PointF? = null
        var minDistance = Float.MAX_VALUE
        for (point in points) {
            val distance = calculateDistance(x, y, point.x, point.y)
            if (distance < minDistance) {
                minDistance = distance
                nearestPoint = point
            }
        }
        return nearestPoint
    }

    private fun calculateDistance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        return sqrt(dx * dx + dy * dy)
    }

    private fun calculatePathLength(points: List<PointF>): Float {
        var length = 0f
        for (i in 1 until points.size) {
            length += calculateDistance(points[i - 1].x, points[i - 1].y, points[i].x, points[i].y)
        }
        return length
    }

    private fun calculateProgressAlongPath(points: List<PointF>, currentPoint: PointF): Float {
        var progress = 0f
        for (i in 1 until points.size) {
            val segmentLength = calculateDistance(points[i - 1].x, points[i - 1].y, points[i].x, points[i].y)
            val distanceToStart = calculateDistance(currentPoint.x, currentPoint.y, points[i - 1].x, points[i - 1].y)
            val distanceToEnd = calculateDistance(currentPoint.x, currentPoint.y, points[i].x, points[i].y)
            if (abs(distanceToStart + distanceToEnd - segmentLength) < 20f) { // Increased tolerance for progress calculation
                progress += distanceToStart
                break
            } else {
                progress += segmentLength
            }
        }
        return progress
    }

    private fun mapTouchToCanvas(x: Float, y: Float): PointF {
        val pivotX = width / 2f
        val pivotY = height / 2f
        val mappedX = (x - pivotX) / scaleFactor + pivotX
        val mappedY = (y - pivotY) / scaleFactor + pivotY
        return PointF(mappedX, mappedY)
    }

    private fun rebuildTransformedGeometry() {
        if (characterToDraw.isEmpty() || width == 0 || height == 0) {
            targetPath.reset()
            transformedPoints = emptyList()
            invalidate()
            return
        }

        // Generate a path from the character for tracing detection
        val textBounds = Rect()
        textPathPaint.getTextBounds(characterToDraw, 0, characterToDraw.length, textBounds)

        // Calculate a scaling factor to make the text fit within the view, considering the fixed textSize
        val desiredTextWidth = textBounds.width().toFloat()
        val desiredTextHeight = textBounds.height().toFloat()

        val availableWidth = width - 2 * padding
        val availableHeight = height - 2 * padding

        val scaleW = availableWidth / desiredTextWidth
        val scaleH = availableHeight / desiredTextHeight
        val scale = minOf(scaleW, scaleH).coerceAtMost(1.0f) // Don't upscale beyond natural size for tracing

        val charPath = Path()
        textPathPaint.getTextPath(characterToDraw, 0, characterToDraw.length, 0f, 0f, charPath)

        // Center the text path initially
        val pathBounds = RectF()
        charPath.computeBounds(pathBounds, true)

        val translateMatrix = Matrix()
        translateMatrix.postTranslate(-pathBounds.centerX(), -pathBounds.centerY())
        charPath.transform(translateMatrix)

        // Now scale it
        val scaleMatrix = Matrix()
        scaleMatrix.postScale(scale, scale)
        charPath.transform(scaleMatrix)

        charPath.computeBounds(pathBounds, true)

        val finalTranslateX = width / 2f - pathBounds.centerX()
        val finalTranslateY = height / 2f - pathBounds.centerY()

        val finalTranslateMatrix = Matrix()
        finalTranslateMatrix.postTranslate(finalTranslateX, finalTranslateY)
        charPath.transform(finalTranslateMatrix)

        // Convert Path to list of points for `findNearestPointOnPath`
        val pathMeasure = PathMeasure(charPath, false)
        val pathLength = pathMeasure.length
        val numPoints = (pathLength / 5f).toInt() + 1 // Sample points every 5f
        val sampledPoints = mutableListOf<PointF>()
        val pos = floatArrayOf(0f, 0f)

        for (i in 0..numPoints) {
            val distance = (i * pathLength) / numPoints.toFloat()
            pathMeasure.getPosTan(distance, pos, null)
            sampledPoints.add(PointF(pos[0], pos[1]))
        }
        transformedPoints = sampledPoints
        targetPath.set(charPath)

        invalidate()
    }

    /** Public API **/
    fun setTracingPath(path: TracingPath, character: String) {
        this.tracingPath = path
        this.characterToDraw = character
        userPath.reset()
        isCompleted = false
        tracingProgress = 0f
        rebuildTransformedGeometry()
    }

    fun resetTracing() {
        userPath.reset()
        isTracing = false
        isCompleted = false
        tracingProgress = 0f
        invalidate()
    }

    fun setOnTracingProgress(callback: (Float) -> Unit) { onTracingProgress = callback }
    fun setOnTracingComplete(callback: () -> Unit) { onTracingComplete = callback }
    fun setOnTracingError(callback: (String) -> Unit) { onTracingError = callback }

    fun getTracingProgress(): Float = tracingProgress
    fun isTracingCompleted(): Boolean = isCompleted

    fun setCompletionThreshold(threshold: Float) { completionThreshold = threshold.coerceIn(0.1f, 1.0f) }
    fun setExtraToleranceMargin(pixels: Float) { extraToleranceMarginPx = pixels.coerceAtLeast(0f) }
    fun setScaleFactor(scale: Float) { scaleFactor = scale.coerceIn(1.0f, 3.0f); invalidate() }
    fun getScaleFactor(): Float = scaleFactor

    // Optionally re-enable guides if needed later
    fun setShowGuides(show: Boolean) { showGuides = show; invalidate() }
    fun setShowUserStroke(show: Boolean) { showUserStroke = show; invalidate() }
}
